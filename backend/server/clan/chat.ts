/**
 *  Kyora · Clan · modul chat, moderasi chat, dan pengumuman clan
 */
import { dilarang, keBalasan, terlaluSering, tidakDitemukan, tidakValid } from "./errors.ts";
import { cariKataKasarClan } from "./kataKasar.ts";
import { punyaIzin } from "./permission.ts";
import type { KonteksClan, PenanganRute } from "./types.ts";
import {
  cekRpcOk,
  decodeCursor,
  mengandungKataTerlarang,
  encodeCursor,
  enc,
  hitungOnline,
  parseLimit,
  petaPengguna,
  wajibLogin,
  wajibUuid,
} from "./validation.ts";

export function sanitasiPesan(raw: unknown): string {
  // Hapus karakter kontrol (kecuali newline/tab) dan tag HTML untuk cegah XSS/injeksi
  const clean = String(raw ?? "")
    // deno-lint-ignore no-control-regex
    .replace(/[\u0000-\u0008\u000B-\u001F\u007F]/g, "")
    .replace(/<[^>]*>/g, "")
    .trim();
  if (!clean || clean.length > 1000) {
    throw tidakValid("Pesan harus berisi 1–1000 karakter.");
  }
  return clean;
}

export const penanganChat: PenanganRute = async (k: KonteksClan) => {
  const { req, path, method, q, deps } = k;

  try {
    // --------------------------------------------------------- chat messages ----
    const matchChat = path.match(/^\/clan\/([^/]+)\/chat$/);
    if (matchChat && method === "GET") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchChat[1], "ID clan");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa membaca chat.");

      const limit = parseLimit(q, 30, 50);
      const cursor = decodeCursor(q.get("cursor"));
      const after = (q.get("after") ?? "").trim();

      let filter = `clan_id=eq.${enc(clanId)}&deleted_at=is.null`;
      if (after) {
        filter += `&created_at=gt.${enc(after)}`;
      } else if (cursor) {
        filter += `&or=(created_at.lt.${enc(cursor.t)},and(created_at.eq.${enc(cursor.t)},id.lt.${enc(cursor.id)}))`;
      }

      const [list, allMembers] = await Promise.all([
        deps.rows(
          `clan_chat_messages?select=*&${filter}&order=created_at.desc,id.desc&limit=${limit + 1}`,
        ),
        deps.rows(`clan_members?select=user_id,role&clan_id=eq.${enc(clanId)}&limit=500`),
      ]);

      const hasMore = list.length > limit;
      const slice = hasMore ? list.slice(0, limit) : list;
      // deno-lint-ignore no-explicit-any
      const memberIds = allMembers.map((m: any) => String(m.user_id));
      // deno-lint-ignore no-explicit-any
      const msgUserIds = slice.map((m: any) => String(m.user_id));
      const usersMap = await petaPengguna(deps, [...memberIds, ...msgUserIds]);
      // deno-lint-ignore no-explicit-any
      const roleMap = new Map(allMembers.map((m: any) => [String(m.user_id), String(m.role)]));

      // deno-lint-ignore no-explicit-any
      const items = slice.map((m: any) => {
        const u = usersMap.get(String(m.user_id));
        return {
          id: String(m.id),
          clan_id: String(m.clan_id),
          user_id: String(m.user_id),
          role: roleMap.get(String(m.user_id)) ?? "member",
          name: u ? String(u.name ?? "") : "Pengguna",
          avatar_url: u ? String(u.avatar_url ?? "") : "",
          online: u ? hitungOnline(u.last_seen_at) : false,
          body: String(m.body),
          reply_id: m.reply_id ? String(m.reply_id) : null,
          created_at: String(m.created_at),
        };
      });

      const online_count = memberIds.filter((uid: string) => {
        const u = usersMap.get(uid);
        return u ? hitungOnline(u.last_seen_at) : false;
      }).length;

      const last = slice.at(-1);
      const next_cursor = hasMore && last ? encodeCursor(String(last.created_at), String(last.id)) : null;

      return deps.ok({ items, next_cursor, online_count });
    }

    if (matchChat && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchChat[1], "ID clan");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length) throw dilarang("Hanya anggota clan yang bisa mengirim pesan.");

      // Cek mute aktif
      const mutes = await deps.rows(
        `clan_chat_mutes?select=muted_until,reason&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&muted_until=gt.${enc(new Date().toISOString())}&limit=1`,
      );
      if (mutes.length) {
        throw dilarang(`Kamu sedang dibisukan di chat clan hingga ${String(mutes[0].muted_until)}.`);
      }

      // Rate limit 2 detik antar pesan
      const recent = await deps.rows(
        `clan_chat_messages?select=created_at&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&order=created_at.desc&limit=1`,
      );
      if (recent.length) {
        const diff = Date.now() - Date.parse(String(recent[0].created_at));
        if (!Number.isNaN(diff) && diff < 2000) {
          throw terlaluSering("Sabar ya — tunggu 2 detik sebelum mengirim pesan lagi.");
        }
      }

      const body = await deps.readBody();
      const text = sanitasiPesan(body.body);
      if (cariKataKasarClan(text)) {
        throw tidakValid("Pesan memuat kata yang tidak boleh dipakai. Tolong tulis dengan cara lain.");
      }
      const replyId = body.reply_id ? wajibUuid(body.reply_id, "ID pesan balasan") : null;
      const nowIso = new Date().toISOString();
      const id = crypto.randomUUID();

      const inserted = await deps.rows(`clan_chat_messages`, {
        method: "POST",
        body: JSON.stringify({
          id,
          clan_id: clanId,
          user_id: me.sub,
          body: text,
          reply_id: replyId,
          created_at: nowIso,
        }),
      });

      return deps.ok({
        message: inserted[0] ?? {
          id,
          clan_id: clanId,
          user_id: me.sub,
          body: text,
          reply_id: replyId,
          created_at: nowIso,
        },
      });
    }

    // DELETE /clan/:id/chat/:msgId
    const matchDelMsg = path.match(/^\/clan\/([^/]+)\/chat\/([^/]+)$/);
    if (matchDelMsg && method === "DELETE") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchDelMsg[1], "ID clan");
      const msgId = wajibUuid(matchDelMsg[2], "ID pesan");

      const [mem, msgs] = await Promise.all([
        deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`),
        deps.rows(`clan_chat_messages?select=id,user_id,deleted_at&id=eq.${enc(msgId)}&clan_id=eq.${enc(clanId)}&limit=1`),
      ]);
      if (!mem.length) throw dilarang("Kamu bukan anggota clan ini.");
      if (!msgs.length || msgs[0].deleted_at) throw tidakDitemukan("Pesan tidak ditemukan.");

      const isOwner = String(msgs[0].user_id) === me.sub;
      if (!isOwner && !punyaIzin(mem[0].role, "moderate_chat")) {
        throw dilarang("Kamu tidak punya izin menghapus pesan ini.");
      }

      await deps.rows(`clan_chat_messages?id=eq.${enc(msgId)}`, {
        method: "PATCH",
        body: JSON.stringify({ deleted_by: me.sub, deleted_at: new Date().toISOString() }),
      });
      return deps.ok({ ok: true, deleted_id: msgId });
    }

    // POST /clan/:id/chat/mute & /unmute
    const matchMute = path.match(/^\/clan\/([^/]+)\/chat\/mute$/);
    if (matchMute && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchMute[1], "ID clan");
      const body = await deps.readBody();
      const targetId = String(body.user_id ?? "").trim();
      if (!targetId) throw tidakValid("user_id target wajib diisi.");
      const minutes = body.minutes !== undefined ? Number(body.minutes) : 30;
      const reason = String(body.reason ?? "").trim().slice(0, 200);

      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_mute_member", {
          p_actor: me.sub,
          p_clan_id: clanId,
          p_target_id: targetId,
          p_minutes: minutes,
          p_reason: reason,
        }),
        "Gagal membisukan anggota.",
      );
      return deps.ok(res);
    }

    const matchUnmute = path.match(/^\/clan\/([^/]+)\/chat\/unmute$/);
    if (matchUnmute && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchUnmute[1], "ID clan");
      const body = await deps.readBody();
      const targetId = String(body.user_id ?? "").trim();
      if (!targetId) throw tidakValid("user_id target wajib diisi.");

      const res = cekRpcOk(
        await deps.rpcJson("kyora_clan_unmute_member", {
          p_actor: me.sub,
          p_clan_id: clanId,
          p_target_id: targetId,
        }),
        "Gagal membuka mute anggota.",
      );
      return deps.ok(res);
    }

    // ------------------------------------------------------------- announcements ----
    const matchAnn = path.match(/^\/clan\/([^/]+)\/announcements$/);
    if (matchAnn && method === "GET") {
      const clanId = wajibUuid(matchAnn[1], "ID clan");
      const clans = await deps.rows(`clans?select=id&id=eq.${enc(clanId)}&status=eq.active&limit=1`);
      if (!clans.length) throw tidakDitemukan("Clan tidak ditemukan.");

      const limit = parseLimit(q, 20, 50);
      const items = await deps.rows(
        `clan_announcements?select=*&clan_id=eq.${enc(clanId)}&order=pinned.desc,created_at.desc,id.desc&limit=${limit}`,
      );
      // deno-lint-ignore no-explicit-any
      const authorIds = items.map((a: any) => String(a.author_id ?? "")).filter(Boolean);
      const usersMap = await petaPengguna(deps, authorIds);
      return deps.ok({
        // deno-lint-ignore no-explicit-any
        items: items.map((a: any) => {
          const u = a.author_id ? usersMap.get(String(a.author_id)) : null;
          return {
            ...a,
            author_name: u ? String(u.name ?? "") : "Pengurus",
          };
        }),
      });
    }

    if (matchAnn && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchAnn[1], "ID clan");
      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length || !punyaIzin(mem[0].role, "post_announcement")) {
        throw dilarang("Kamu tidak punya izin membuat pengumuman.");
      }

      const body = await deps.readBody();
      const title = String(body.title ?? "").replace(/<[^>]*>/g, "").trim();
      const text = String(body.body ?? "").replace(/<[^>]*>/g, "").trim();
      if (title.length < 2 || title.length > 100) throw tidakValid("Judul pengumuman harus 2–100 karakter.");
      if (text.length < 1 || text.length > 2000) throw tidakValid("Isi pengumuman harus 1–2000 karakter.");
      if (mengandungKataTerlarang(title) || mengandungKataTerlarang(text)) {
        throw tidakValid("Pengumuman memuat kata yang tidak boleh dipakai.");
      }

      const pinned = body.pinned === true && punyaIzin(mem[0].role, "pin_announcement");
      const inserted = await deps.rows(`clan_announcements`, {
        method: "POST",
        body: JSON.stringify({
          clan_id: clanId,
          author_id: me.sub,
          title,
          body: text,
          pinned,
        }),
      });
      return deps.ok({ announcement: inserted[0] ?? null });
    }

    const matchAnnItem = path.match(/^\/clan\/([^/]+)\/announcements\/([^/]+)$/);
    if (matchAnnItem && method === "PATCH") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchAnnItem[1], "ID clan");
      const annId = wajibUuid(matchAnnItem[2], "ID pengumuman");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length || !punyaIzin(mem[0].role, "post_announcement")) {
        throw dilarang("Kamu tidak punya izin mengubah pengumuman.");
      }

      const body = await deps.readBody();
      const patch: Record<string, unknown> = { updated_at: new Date().toISOString() };
      if (body.title !== undefined) {
        const title = String(body.title).replace(/<[^>]*>/g, "").trim();
        if (title.length < 2 || title.length > 100) throw tidakValid("Judul pengumuman harus 2–100 karakter.");
        if (mengandungKataTerlarang(title)) throw tidakValid("Judul pengumuman memuat kata yang tidak boleh dipakai.");
        patch.title = title;
      }
      if (body.body !== undefined) {
        const text = String(body.body).replace(/<[^>]*>/g, "").trim();
        if (text.length < 1 || text.length > 2000) throw tidakValid("Isi pengumuman harus 1–2000 karakter.");
        if (mengandungKataTerlarang(text)) throw tidakValid("Isi pengumuman memuat kata yang tidak boleh dipakai.");
        patch.body = text;
      }
      if (body.pinned !== undefined) {
        if (!punyaIzin(mem[0].role, "pin_announcement")) {
          throw dilarang("Kamu tidak punya izin menyematkan pengumuman.");
        }
        patch.pinned = body.pinned === true;
      }

      const updated = await deps.rows(`clan_announcements?id=eq.${enc(annId)}&clan_id=eq.${enc(clanId)}`, {
        method: "PATCH",
        body: JSON.stringify(patch),
      });
      if (!updated.length) throw tidakDitemukan("Pengumuman tidak ditemukan.");
      return deps.ok({ announcement: updated[0] });
    }

    if (matchAnnItem && method === "DELETE") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchAnnItem[1], "ID clan");
      const annId = wajibUuid(matchAnnItem[2], "ID pengumuman");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length || !punyaIzin(mem[0].role, "post_announcement")) {
        throw dilarang("Kamu tidak punya izin menghapus pengumuman.");
      }

      const existing = await deps.rows(`clan_announcements?select=id&id=eq.${enc(annId)}&clan_id=eq.${enc(clanId)}&limit=1`);
      if (!existing.length) throw tidakDitemukan("Pengumuman tidak ditemukan.");

      await deps.rows(`clan_announcements?id=eq.${enc(annId)}&clan_id=eq.${enc(clanId)}`, {
        method: "DELETE",
      });
      return deps.ok({ ok: true, deleted_id: annId });
    }

    const matchAnnPin = path.match(/^\/clan\/([^/]+)\/announcements\/([^/]+)\/pin$/);
    if (matchAnnPin && method === "POST") {
      const me = await deps.identify(req);
      wajibLogin(me);
      const clanId = wajibUuid(matchAnnPin[1], "ID clan");
      const annId = wajibUuid(matchAnnPin[2], "ID pengumuman");

      const mem = await deps.rows(`clan_members?select=role&clan_id=eq.${enc(clanId)}&user_id=eq.${enc(me.sub)}&limit=1`);
      if (!mem.length || !punyaIzin(mem[0].role, "pin_announcement")) {
        throw dilarang("Kamu tidak punya izin menyematkan pengumuman.");
      }

      const body = await deps.readBody();
      const pinned = body.pinned !== false;
      const updated = await deps.rows(`clan_announcements?id=eq.${enc(annId)}&clan_id=eq.${enc(clanId)}`, {
        method: "PATCH",
        body: JSON.stringify({ pinned, updated_at: new Date().toISOString() }),
      });
      if (!updated.length) throw tidakDitemukan("Pengumuman tidak ditemukan.");
      return deps.ok({ announcement: updated[0] });
    }

    return null;
  } catch (err) {
    return keBalasan(err, deps.fail);
  }
};
