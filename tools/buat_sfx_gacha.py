"""Sintesis sound effect gacha Kyora (orisinal, tanpa sampel luar). Jalankan dari akar repo."""
import math, random, struct, wave

SR = 22050
random.seed(7)


def simpan(nama, data):
    puncak = max(abs(x) for x in data) or 1
    with wave.open(f"app/src/main/res/raw/{nama}.wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", int(x / puncak * 0.85 * 32767)) for x in data))


def kosong(d):
    return [0.0] * int(SR * d)


def nada(buf, mulai, f, d, vol=1.0, redam=5.0):
    """Nada lonceng kristal: dasar + harmonik inharmonik, meluruh eksponensial."""
    awal = int(mulai * SR)
    for i in range(int(d * SR)):
        if awal + i >= len(buf):
            break
        t = i / SR
        env = min(t / 0.005, 1) * math.exp(-redam * t)
        s = math.sin(2 * math.pi * f * t) + 0.4 * math.sin(2 * math.pi * f * 2.76 * t) + 0.2 * math.sin(2 * math.pi * f * 5.4 * t)
        buf[awal + i] += s * env * vol


# Pengisian energi: nada menyapu naik + getaran makin cepat.
b = kosong(1.8); fase = 0.0; trem = 0.0
for i in range(len(b)):
    p = i / len(b)
    fase += 2 * math.pi * (110 + 700 * p * p) / SR
    trem += 2 * math.pi * (5 + 22 * p) / SR
    b[i] = (math.sin(fase) + 0.35 * math.sin(2.01 * fase)) * (0.25 + 0.75 * p) * (0.7 + 0.3 * math.sin(trem)) * min(i / 800, 1, (len(b) - i) / 800)
for k in range(14):
    nada(b, 0.2 + k * 0.11, 900 + k * 130, 0.2, 0.15 + k * 0.02, 18)
simpan("gacha_isi", b)

# Ledakan: dentum rendah + desis + pecahan kaca.
b = kosong(1.1); lp = 0.0
for i in range(len(b)):
    t = i / SR
    lp += 0.25 * (random.uniform(-1, 1) - lp)
    b[i] = math.sin(2 * math.pi * (90 * t - 30 * t * t)) * math.exp(-4 * t) * 1.4 + lp * math.exp(-7 * t) * 1.6
for k in range(18):
    nada(b, random.uniform(0, 0.25), random.uniform(1500, 4200), 0.5, 0.14, 11)
simpan("gacha_ledak", b)

# Kartu terbuka biasa.
b = kosong(0.35)
nada(b, 0, 1174.7, 0.35, 1.0, 14); nada(b, 0.05, 1760, 0.3, 0.6, 14)
simpan("gacha_buka", b)

# Epik: arpeggio naik.
b = kosong(1.4)
for k, f in enumerate([523.3, 659.3, 784, 1046.5, 1318.5]):
    nada(b, k * 0.09, f, 1.0, 0.8, 3.5)
simpan("gacha_epik", b)

# Legendaris: fanfare akor + taburan kilau.
b = kosong(2.4)
for k, f in enumerate([392, 523.3, 659.3, 784]):
    nada(b, k * 0.12, f, 1.2, 0.8, 3)
for f in [523.3, 659.3, 784, 1046.5, 1568]:
    nada(b, 0.55, f, 1.8, 0.7, 1.8)
for k in range(24):
    nada(b, 0.6 + k * 0.06, random.uniform(2000, 4500), 0.3, 0.12, 14)
simpan("gacha_legendaris", b)

# Kepak sayap Imortal: desir udara yang menyapu naik-turun + dentum rendah. Diputar tiap kepakan.
b = kosong(0.6); lp = 0.0; lp2 = 0.0
for i in range(len(b)):
    t = i / SR
    # Selubung: naik cepat (sayap menyapu), lalu turun pelan.
    env = min(t / 0.09, 1) * math.exp(-5.5 * max(t - 0.09, 0))
    # Penyaring lolos-rendah yang terbuka lalu menutup: bunyi "fwoosh".
    a = 0.06 + 0.5 * math.sin(math.pi * min(t / 0.45, 1)) ** 2
    lp += a * (random.uniform(-1, 1) - lp)
    lp2 += 0.35 * (lp - lp2)
    thump = math.sin(2 * math.pi * (95 - 55 * min(t / 0.25, 1)) * t) * math.exp(-14 * t) * 0.9
    b[i] = lp2 * env * 2.2 + thump
simpan("gacha_kepak", b)
