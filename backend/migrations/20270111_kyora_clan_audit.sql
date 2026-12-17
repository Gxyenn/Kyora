-- Kyora · Clan · Audit: gacha tanpa fallback lintas rarity, peluang berbobot, pity konsisten,
-- dan penguncian transaksi donasi/klaim harian agar aman terhadap request bersamaan.
-- Aman dijalankan berulang. Tidak ada DROP/TRUNCATE/DELETE data pengguna.
SELECT pg_advisory_xact_lock(20270111);

-- ------------------------------------------------------- rarity hanya dari item aktif ----
-- Memilih rarity dari daftar rarity yang benar-benar punya item aktif, dengan rate
-- dinormalisasi ke 100%. Pity hanya berlaku bila rarity tersebut tersedia.
CREATE OR REPLACE FUNCTION public.kyora_clan_gacha_rarity_available(
  p_roll DOUBLE PRECISION,
  p_pity_leg INTEGER,
  p_pity_myth INTEGER
)
RETURNS TEXT
LANGUAGE plpgsql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_leg INTEGER := greatest(coalesce((SELECT pity_legendary FROM public.clan_admin_settings WHERE id = 1), 50), 1);
  v_myth INTEGER := greatest(coalesce((SELECT pity_mythic FROM public.clan_admin_settings WHERE id = 1), 100), 1);
  v_c BOOLEAN := false;
  v_r BOOLEAN := false;
  v_e BOOLEAN := false;
  v_l BOOLEAN := false;
  v_m BOOLEAN := false;
  v_total NUMERIC := 0;
  v_acc NUMERIC := 0;
  v_roll NUMERIC := least(greatest(coalesce(p_roll, 0), 0), 0.999999999);
BEGIN
  SELECT
    bool_or(rarity = 'C'), bool_or(rarity = 'R'), bool_or(rarity = 'E'),
    bool_or(rarity = 'L'), bool_or(rarity = 'M')
  INTO v_c, v_r, v_e, v_l, v_m
  FROM public.clan_gacha_items WHERE is_active = true;

  IF coalesce(p_pity_myth, 0) >= v_myth - 1 AND v_m THEN RETURN 'M'; END IF;
  IF coalesce(p_pity_leg, 0) >= v_leg - 1 AND v_l THEN RETURN 'L'; END IF;

  v_total := (CASE WHEN v_c THEN 60 ELSE 0 END)
           + (CASE WHEN v_r THEN 25 ELSE 0 END)
           + (CASE WHEN v_e THEN 10 ELSE 0 END)
           + (CASE WHEN v_l THEN 4 ELSE 0 END)
           + (CASE WHEN v_m THEN 1 ELSE 0 END);
  IF v_total = 0 THEN RETURN NULL; END IF;

  v_acc := (CASE WHEN v_c THEN 60 ELSE 0 END) / v_total;
  IF v_roll < v_acc THEN RETURN 'C'; END IF;
  v_acc := v_acc + (CASE WHEN v_r THEN 25 ELSE 0 END) / v_total;
  IF v_roll < v_acc THEN RETURN 'R'; END IF;
  v_acc := v_acc + (CASE WHEN v_e THEN 10 ELSE 0 END) / v_total;
  IF v_roll < v_acc THEN RETURN 'E'; END IF;
  v_acc := v_acc + (CASE WHEN v_l THEN 4 ELSE 0 END) / v_total;
  IF v_roll < v_acc THEN RETURN 'L'; END IF;
  IF v_m THEN RETURN 'M'; END IF;
  IF v_l THEN RETURN 'L'; END IF;
  IF v_e THEN RETURN 'E'; END IF;
  IF v_r THEN RETURN 'R'; END IF;
  RETURN 'C';
END;
$$;

-- ------------------------------------------------------- gacha pull (versi audit) ----
CREATE OR REPLACE FUNCTION public.kyora_clan_gacha_pull(
  p_actor TEXT,
  p_clan_id UUID,
  p_count INTEGER DEFAULT 1
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_role TEXT;
  v_count INTEGER := coalesce(p_count, 1);
  v_cost BIGINT;
  v_wallet public.clan_wallets%ROWTYPE;
  v_pity public.clan_gacha_pity%ROWTYPE;
  v_leg0 INTEGER;
  v_myth0 INTEGER;
  v_leg INTEGER;
  v_myth INTEGER;
  v_rarities TEXT[] := ARRAY[]::TEXT[];
  v_roll DOUBLE PRECISION;
  v_rarity TEXT;
  v_has_rare BOOLEAN := false;
  v_item public.clan_gacha_items%ROWTYPE;
  v_dup BOOLEAN;
  v_refund BIGINT;
  v_refund_total BIGINT := 0;
  v_results JSONB := '[]'::jsonb;
  v_guarantee BOOLEAN := false;
  v_i INTEGER;
  v_balance_after BIGINT;
  v_ganti TEXT;
BEGIN
  IF v_count NOT IN (1, 10) THEN
    RETURN jsonb_build_object('ok', false, 'status', 400, 'error', 'Jumlah pull harus 1 atau 10.');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM public.clans WHERE id = p_clan_id AND status = 'active') THEN
    RETURN jsonb_build_object('ok', false, 'status', 404, 'error', 'Clan tidak ditemukan.');
  END IF;
  SELECT role INTO v_role FROM public.clan_members WHERE clan_id = p_clan_id AND user_id = p_actor;
  IF v_role IS NULL OR v_role NOT IN ('leader', 'vice') THEN
    RETURN jsonb_build_object('ok', false, 'status', 403, 'error', 'Hanya Leader atau Vice yang bisa membuka gacha clan.');
  END IF;
  IF NOT EXISTS (SELECT 1 FROM public.clan_gacha_items WHERE is_active = true) THEN
    RETURN jsonb_build_object('ok', false, 'status', 409, 'error', 'Katalog gacha sedang kosong.');
  END IF;

  v_cost := public.kyora_clan_gacha_cost(v_count);
  SELECT * INTO v_wallet FROM public.clan_wallets WHERE clan_id = p_clan_id FOR UPDATE;
  IF NOT FOUND OR v_wallet.balance < v_cost THEN
    RETURN jsonb_build_object('ok', false, 'status', 409, 'error', 'Saldo kas clan tidak mencukupi untuk gacha.');
  END IF;

  INSERT INTO public.clan_gacha_pity (clan_id) VALUES (p_clan_id) ON CONFLICT DO NOTHING;
  SELECT * INTO v_pity FROM public.clan_gacha_pity WHERE clan_id = p_clan_id FOR UPDATE;
  v_leg0 := v_pity.pulls_since_legendary;
  v_myth0 := v_pity.pulls_since_mythic;
  v_leg := v_leg0;
  v_myth := v_myth0;

  FOR v_i IN 1..v_count LOOP
    v_roll := random();
    v_rarity := public.kyora_clan_gacha_rarity_available(v_roll, v_leg, v_myth);
    IF v_rarity IS NULL THEN
      RAISE EXCEPTION 'Katalog gacha kosong.';
    END IF;
    v_rarities := array_append(v_rarities, v_rarity);
    IF v_rarity IN ('R','E','L','M') THEN v_has_rare := true; END IF;
    IF v_rarity = 'M' THEN v_leg := 0; v_myth := 0;
    ELSIF v_rarity = 'L' THEN v_leg := 0; v_myth := v_myth + 1;
    ELSE v_leg := v_leg + 1; v_myth := v_myth + 1; END IF;
  END LOOP;

  IF v_count = 10 AND NOT v_has_rare THEN
    -- Jaminan 10x: ganti pull pertama dengan rarity R+ yang benar-benar tersedia.
    SELECT CASE
      WHEN bool_or(rarity = 'R') THEN 'R'
      WHEN bool_or(rarity = 'E') THEN 'E'
      WHEN bool_or(rarity = 'L') THEN 'L'
      WHEN bool_or(rarity = 'M') THEN 'M'
      ELSE NULL END
    INTO v_ganti FROM public.clan_gacha_items WHERE is_active = true;
    IF v_ganti IS NOT NULL THEN
      v_rarities[1] := v_ganti;
      v_guarantee := true;
      -- Hitung ulang pity dari daftar rarity final agar counter konsisten.
      v_leg := v_leg0;
      v_myth := v_myth0;
      FOR v_i IN 1..v_count LOOP
        IF v_rarities[v_i] = 'M' THEN v_leg := 0; v_myth := 0;
        ELSIF v_rarities[v_i] = 'L' THEN v_leg := 0; v_myth := v_myth + 1;
        ELSE v_leg := v_leg + 1; v_myth := v_myth + 1; END IF;
      END LOOP;
    END IF;
  END IF;

  UPDATE public.clan_wallets
  SET balance = v_wallet.balance - v_cost,
      total_out = v_wallet.total_out + v_cost,
      updated_at = now()
  WHERE clan_id = p_clan_id;
  v_balance_after := v_wallet.balance - v_cost;

  INSERT INTO public.clan_wallet_ledger (
    clan_id, tx_type, amount, actor_id, balance_before, balance_after, note
  ) VALUES (
    p_clan_id, 'gacha_pull', v_cost, p_actor, v_wallet.balance, v_balance_after,
    format('Gacha item %sx', v_count)
  );

  FOR v_i IN 1..v_count LOOP
    -- Pilih item aktif pada rarity terpilih dengan bobot (weight) masing-masing item.
    SELECT * INTO v_item FROM public.clan_gacha_items
    WHERE rarity = v_rarities[v_i] AND is_active = true
    ORDER BY pow(random(), 1.0 / greatest(coalesce(weight, 1), 1)) DESC
    LIMIT 1;
    IF NOT FOUND THEN
      -- Tidak ada fallback lintas rarity: batalkan seluruh transaksi.
      RAISE EXCEPTION 'Item gacha untuk rarity % tidak tersedia.', v_rarities[v_i];
    END IF;
    v_dup := EXISTS (SELECT 1 FROM public.clan_gacha_inventory WHERE clan_id = p_clan_id AND item_id = v_item.id);
    v_refund := 0;
    IF v_dup THEN
      v_refund := public.kyora_clan_gacha_refund(v_item.rarity);
      v_refund_total := v_refund_total + v_refund;
    ELSE
      INSERT INTO public.clan_gacha_inventory (clan_id, item_id) VALUES (p_clan_id, v_item.id);
    END IF;
    INSERT INTO public.clan_gacha_history (
      clan_id, actor_id, item_id, item_name, rarity, is_duplicate, refund_kyrstal, batch_size, batch_index
    ) VALUES (
      p_clan_id, p_actor, v_item.id, v_item.name, v_item.rarity, v_dup, v_refund, v_count, v_i
    );
    v_results := v_results || jsonb_build_array(jsonb_build_object(
      'item_id', v_item.id, 'name', v_item.name, 'kind', v_item.kind,
      'rarity', v_item.rarity, 'color_hex', v_item.color_hex, 'symbol', v_item.symbol,
      'icon', coalesce(nullif(v_item.icon, ''), CASE v_item.kind WHEN 'warna' THEN 'warna' ELSE 'perisai' END),
      'weight', coalesce(v_item.weight, 1),
      'is_duplicate', v_dup, 'refund_kyrstal', v_refund
    ));
  END LOOP;

  IF v_refund_total > 0 THEN
    UPDATE public.clan_wallets
    SET balance = balance + v_refund_total,
        total_in = total_in + v_refund_total,
        updated_at = now()
    WHERE clan_id = p_clan_id;
    INSERT INTO public.clan_wallet_ledger (
      clan_id, tx_type, amount, actor_id, balance_before, balance_after, note
    ) VALUES (
      p_clan_id, 'gacha_refund', v_refund_total, p_actor,
      v_balance_after, v_balance_after + v_refund_total, 'Refund duplikat gacha'
    );
    v_balance_after := v_balance_after + v_refund_total;
  END IF;

  UPDATE public.clan_gacha_pity
  SET pulls_since_legendary = v_leg,
      pulls_since_mythic = v_myth,
      total_pulls = total_pulls + v_count,
      updated_at = now()
  WHERE clan_id = p_clan_id;

  RETURN jsonb_build_object(
    'ok', true, 'count', v_count, 'cost', v_cost, 'results', v_results,
    'refund_total', v_refund_total, 'balance_after', v_balance_after,
    'guarantee_triggered', v_guarantee,
    'pity', jsonb_build_object(
      'pulls_since_legendary', v_leg,
      'pulls_since_mythic', v_myth,
      'total_pulls', v_pity.total_pulls + v_count
    )
  );
END;
$$;

-- ------------------------------------------------------- donasi: kunci per (clan, user) ----
-- Mencegah dua request donasi bersamaan melewati batas harian.
CREATE OR REPLACE FUNCTION public.kyora_clan_donate(
  p_actor TEXT,
  p_clan_id UUID,
  p_amount BIGINT,
  p_idempotency_key TEXT DEFAULT NULL,
  p_note TEXT DEFAULT ''
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_idem TEXT := nullif(btrim(coalesce(p_idempotency_key, '')), '');
  v_existing public.clan_wallet_ledger%ROWTYPE;
  v_user_bal BIGINT;
  v_wallet public.clan_wallets%ROWTYPE;
  v_xp_gain BIGINT;
  v_prog_res JSONB;
  v_today DATE := (now() AT TIME ZONE 'Asia/Jakarta')::date;
  v_total_donated BIGINT;
  v_grade INTEGER;
  v_limit BIGINT;
  v_today_donated BIGINT;
  v_grade_after INTEGER;
BEGIN
  IF p_amount IS NULL OR p_amount < 1 OR p_amount > 100000 THEN
    RETURN jsonb_build_object('ok', false, 'status', 400, 'error', 'Jumlah donasi harus antara 1 hingga 100.000 Kyrstal.');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM public.clans WHERE id = p_clan_id AND status = 'active') THEN
    RETURN jsonb_build_object('ok', false, 'status', 404, 'error', 'Clan tidak ditemukan.');
  END IF;

  IF NOT EXISTS (SELECT 1 FROM public.clan_members WHERE clan_id = p_clan_id AND user_id = p_actor) THEN
    RETURN jsonb_build_object('ok', false, 'status', 403, 'error', 'Hanya anggota clan yang bisa berdonasi ke clan ini.');
  END IF;

  -- Serialisasi per (clan, user) agar batas harian tidak bisa dilewati request paralel.
  PERFORM pg_advisory_xact_lock(hashtext('clan_donate:' || p_clan_id::text || ':' || p_actor));

  IF v_idem IS NOT NULL THEN
    SELECT * INTO v_existing FROM public.clan_wallet_ledger
    WHERE clan_id = p_clan_id AND idempotency_key = v_idem;
    IF FOUND THEN
      RETURN jsonb_build_object('ok', true, 'idempotent', true, 'ledger_id', v_existing.id, 'amount', v_existing.amount, 'balance_after', v_existing.balance_after);
    END IF;
  END IF;

  SELECT coalesce(total_donated, 0) INTO v_total_donated
  FROM public.clan_member_contributions WHERE clan_id = p_clan_id AND user_id = p_actor;
  v_grade := public.kyora_clan_grade_for_donation(coalesce(v_total_donated, 0));
  v_limit := public.kyora_clan_daily_limit(v_grade);
  SELECT coalesce(sum(amount), 0) INTO v_today_donated
  FROM public.clan_daily_donations
  WHERE clan_id = p_clan_id AND user_id = p_actor AND donation_date = v_today;
  IF coalesce(v_today_donated, 0) + p_amount > v_limit THEN
    RETURN jsonb_build_object('ok', false, 'status', 409,
      'error', format('Batas donasi harianmu %s Kyrstal (sudah %s hari ini). Naikkan grade dengan donasi berikutnya.', v_limit, coalesce(v_today_donated, 0)));
  END IF;

  INSERT INTO public.user_kyrstal (user_id, saldo, total_didapat) VALUES (p_actor, 0, 0) ON CONFLICT DO NOTHING;
  SELECT saldo INTO v_user_bal FROM public.user_kyrstal WHERE user_id = p_actor FOR UPDATE;
  IF coalesce(v_user_bal, 0) < p_amount THEN
    RETURN jsonb_build_object('ok', false, 'status', 409, 'error', 'Saldo Kyrstal kamu tidak mencukupi.');
  END IF;

  INSERT INTO public.clan_wallets (clan_id) VALUES (p_clan_id) ON CONFLICT DO NOTHING;
  SELECT * INTO v_wallet FROM public.clan_wallets WHERE clan_id = p_clan_id FOR UPDATE;

  UPDATE public.user_kyrstal
  SET saldo = saldo - p_amount, updated_at = now()
  WHERE user_id = p_actor;

  UPDATE public.clan_wallets
  SET balance = v_wallet.balance + p_amount,
      total_in = v_wallet.total_in + p_amount,
      updated_at = now()
  WHERE clan_id = p_clan_id;

  INSERT INTO public.clan_wallet_ledger (
    clan_id, tx_type, amount, actor_id, balance_before, balance_after, note, idempotency_key
  ) VALUES (
    p_clan_id, 'donation', p_amount, p_actor,
    v_wallet.balance, v_wallet.balance + p_amount,
    left(btrim(coalesce(p_note, '')), 200),
    v_idem
  );

  INSERT INTO public.clan_daily_donations (clan_id, user_id, donation_date, amount)
  VALUES (p_clan_id, p_actor, v_today, p_amount)
  ON CONFLICT (clan_id, user_id, donation_date) DO UPDATE SET
    amount = public.clan_daily_donations.amount + EXCLUDED.amount,
    updated_at = now();

  v_xp_gain := p_amount * 10;
  v_prog_res := public.kyora_clan_add_xp_internal(p_clan_id, p_actor, v_xp_gain, p_amount);
  v_grade_after := public.kyora_clan_grade_for_donation(coalesce(v_total_donated, 0) + p_amount);

  RETURN jsonb_build_object(
    'ok', true,
    'amount', p_amount,
    'xp_gained', v_xp_gain,
    'grade_before', v_grade,
    'grade_after', v_grade_after,
    'daily_limit', public.kyora_clan_daily_limit(v_grade_after),
    'today_donated', coalesce(v_today_donated, 0) + p_amount,
    'user_balance_after', v_user_bal - p_amount,
    'wallet_balance_after', (SELECT balance FROM public.clan_wallets WHERE clan_id = p_clan_id),
    'progression', v_prog_res
  );
EXCEPTION
  WHEN unique_violation THEN
    IF v_idem IS NOT NULL THEN
      SELECT * INTO v_existing FROM public.clan_wallet_ledger
      WHERE clan_id = p_clan_id AND idempotency_key = v_idem;
      IF FOUND THEN
        RETURN jsonb_build_object('ok', true, 'idempotent', true, 'ledger_id', v_existing.id, 'balance_after', v_existing.balance_after);
      END IF;
    END IF;
    RETURN jsonb_build_object('ok', false, 'status', 409, 'error', 'Transaksi bentrok, silakan coba lagi.');
END;
$$;

REVOKE ALL ON FUNCTION public.kyora_clan_gacha_rarity_available(DOUBLE PRECISION, INTEGER, INTEGER) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_clan_gacha_rarity_available(DOUBLE PRECISION, INTEGER, INTEGER) TO service_role;
REVOKE ALL ON FUNCTION public.kyora_clan_gacha_pull(TEXT, UUID, INTEGER) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_clan_gacha_pull(TEXT, UUID, INTEGER) TO service_role;
REVOKE ALL ON FUNCTION public.kyora_clan_donate(TEXT, UUID, BIGINT, TEXT, TEXT) FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.kyora_clan_donate(TEXT, UUID, BIGINT, TEXT, TEXT) TO service_role;

NOTIFY pgrst, 'reload schema';
