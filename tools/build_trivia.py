#!/usr/bin/env python3
"""Build the offline trivia bank from the GBIF Backbone Taxonomy plus curated notes.

The generated file is committed as an app asset. It contains only real accepted ant species
names, their genus, and their authorship string. Nothing is invented: every row names the
GBIF species key it comes from. GBIF data is CC BY 4.0 — attribution is in the app README.
"""
from __future__ import annotations

import argparse
import json
import pathlib
import time
import urllib.parse
import urllib.request

ENDPOINT = "https://api.gbif.org/v1/species/search"
UA = "Formikarya/1.0 (offline ant facts; contact: Edipcm-hash)"
FORMICIDAE_KEY = 4342

CURATED = [
    ("Messor barbarus", "tarla hasatçısı olarak da bilinir; tohumları yuvalarına taşır.", "is also called the field harvester and carries seeds back to the nest.", "AntScout S1·S2"),
    ("Messor barbarus", "kraliçesi 15–20 yıl yaşayabilir; işçi sınıfı büyük başlı majorlar içerir.", "queens may live 15–20 years and the workforce includes large-headed majors.", "AntScout S1"),
    ("Camponotus ligniperda", "kahverengi-siyah renkli iri bir marangoz karıncasıdır; gelişimi 95–112 gün sürer.", "is a large brown-black carpenter ant whose development takes 95–112 days.", "AntScout S3"),
    ("Camponotus ligniperda", "daha çok tek başına toplayıcılık yapar ve kraliçesi 10–15 yıl yaşayabilir.", "forages mostly alone and its queen may live 10–15 years.", "AntScout S3"),
    ("Formica rufa", "kızıl orman karıncasıdır; bir kolonisi 100.000–400.000 işçiye ulaşabilir.", "is the red wood ant; a single colony can hold 100,000–400,000 workers.", "AntWiki S9 · AntScout S4"),
    ("Formica rufa", "savunurken karın asidi püskürtür ve gruplar hâlinde yiyeceğe akın eder.", "sprays formic acid in defence and recruits nestmates in group raids.", "AntScout S4"),
    ("Formica rufa", "kraliçeleri 20–25 yıl yaşayabilir; koloniler sıkça birden fazla kraliçe taşır.", "queens may live 20–25 years and colonies often have more than one queen.", "AntScout S4 · AntWiki S9"),
    ("Lasius niger", "siyah bahçe karıncasıdır; bal özü için yaprak bitlerini izler ve korur.", "is the black garden ant; it tends and protects aphids for honeydew.", "AntScout S6 · AntWiki S13"),
    ("Lasius niger", "işçileri 1–3 yıl, kraliçesi 15–30 yıl yaşayabilir; uçuşu Haziran–Ağustos'tur.", "workers live 1–3 years, queens 15–30 years, and nuptial flights fall in June–August.", "AntScout S6"),
    ("Lasius niger", "yumurtadan işçiye gelişim 23–25 °C'de 28–42 gün sürer.", "development from egg to worker takes 28–42 days at 23–25 °C.", "AntScout S6"),
    ("Pheidole pallidula", "iki biçimli işçi sınıfına sahiptir: küçük işçiler ve iri başlı majorlar.", "has a dimorphic workforce of small workers and large-headed majors.", "AntScout S7 · AntWiki S10"),
    ("Pheidole pallidula", "kraliçe sayısı 1–4 arasında değişebilir; yumurtadan işçiye gelişim 28–35 gündür.", "may have 1–4 queens in a nest; egg-to-worker development takes 28–35 days.", "AntScout S7"),
    ("Tetramorium caespitum", "kaldırım karıncasıdır; yumurta 21, larva 12, pupa 21 günlük evrelerden geçer.", "is the pavement ant; its brood passes through 21 days as eggs, 12 as larvae and 21 as pupae.", "AntScout S8"),
    ("Tetramorium caespitum", "yeni kraliçeleri günde 5–20 yumurta bırakabilir; olgun işçileri 180–365 gün yaşar.", "new queens can lay 5–20 eggs a day; adult workers live 180–365 days.", "Bruder & Gupta 1972 S15 · AntWiki S11"),
]


def fetch(offset: int, limit: int) -> dict:
    params = {
        "rank": "SPECIES",
        "highertaxonKey": str(FORMICIDAE_KEY),
        "status": "ACCEPTED",
        "limit": str(limit),
        "offset": str(offset),
    }
    url = ENDPOINT + "?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept": "application/json"})
    for attempt in range(5):
        try:
            with urllib.request.urlopen(req, timeout=90) as response:
                return json.loads(response.read().decode("utf-8"))
        except Exception as exc:  # noqa: BLE001 - network retries are intentional
            if attempt == 4:
                raise
            print(f"retry {attempt + 1}: {exc}", flush=True)
            time.sleep(4 * (attempt + 1))
    raise RuntimeError("unreachable")


def clean(text: str) -> str:
    return " ".join(text.replace("\t", " ").replace("\n", " ").split())


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("--species", type=int, default=1300)
    ap.add_argument("--offset", type=int, default=0)
    args = ap.parse_args()

    first = fetch(max(0, args.offset), 1)
    total = int(first.get("count", 0))
    print("GBIF accepted Formicidae species:", total, flush=True)
    rows: list[tuple[str, str, str]] = []  # tr, en, source
    for name, tr, en, source in CURATED:
        rows.append((f"{name} {tr}", f"{name} {en}", source))

    seen: set[str] = set()
    per_page = 300
    offset = max(0, args.offset)
    fetched_species = 0
    while fetched_species < args.species and offset < total:
        payload = fetch(offset, per_page)
        results = payload.get("results", [])
        if not results:
            break
        offset += per_page
        added_this_page = 0
        for b in results:
            name = clean(str(b.get("canonicalName") or ""))
            genus = clean(str(b.get("genus") or ""))
            key = str(b.get("key") or "")
            authorship = clean(str(b.get("authorship") or ""))
            status = str(b.get("taxonomicStatus") or "")
            if not name or not genus or name == genus or not key or key in seen:
                continue
            # Yalnızca kabul edilmiş, iki terimli tür adı olan kayıtlar alınır.
            if len(name.split()) < 2 or (status and status != "ACCEPTED"):
                continue
            seen.add(key)
            rows.append((
                f"{name}, {genus} cinsine bağlı gerçek bir karınca türüdür.",
                f"{name} is a real species of ant in the genus {genus}.",
                f"GBIF Backbone · species/{key}",
            ))
            if authorship:
                rows.append((
                    f"{name} türü {authorship} tanımıyla yayımlanmıştır.",
                    f"The ant species {name} was described under the authorship {authorship}.",
                    f"GBIF Backbone · species/{key}",
                ))
            fetched_species += 1
            added_this_page += 1
            if fetched_species >= args.species:
                break
        print(f"offset={offset} species={fetched_species} rows={len(rows)}", flush=True)

    out = pathlib.Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8", newline="\n") as fh:
        fh.write("# Formikarya offline trivia. Facts: curated species notes + GBIF Backbone Taxonomy (CC BY 4.0) statements.\n")
        fh.write("# Format: id<TAB>text_tr<TAB>text_en<TAB>source. Every fact is offline; no network at runtime.\n")
        for i, (tr, en, source) in enumerate(rows, start=1):
            fh.write(f"{i}\t{clean(tr)}\t{clean(en)}\t{clean(source)}\n")
    print(f"wrote {len(rows)} facts ({fetched_species} GBIF species) to {out}", flush=True)


if __name__ == "__main__":
    main()
