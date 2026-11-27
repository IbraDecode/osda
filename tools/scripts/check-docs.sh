#!/usr/bin/env bash
# Validasi struktur dan tautan internal dokumentasi OSDA.
# Skrip ini TIDAK menjalankan build, tes unit, atau pengujian perangkat.
set -uo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT" || exit 1

GAGAL=0

catat_gagal() {
  echo "GAGAL: $1"
  GAGAL=1
}

# 1. File wajib.
FILE_WAJIJ=(
  README.md
  LICENSE
  CHANGELOG.md
  CONTRIBUTING.md
  SECURITY.md
  CODE_OF_CONDUCT.md
  docs/PRD.md
  docs/ARCHITECTURE.md
  docs/ROADMAP.md
  docs/SECURITY.md
  docs/ENGINEERING_DIRECTIVE.md
  docs/POC_PLAN.md
  docs/POC-01-REPORT.md
  docs/AI_TEAM.md
  docs/STATUS.md
  docs/RESEARCH_DOSSIER.md
  docs/adr/README.md
  apps/osda_lab/README.md
  specifications/protocol/v1-envelope.md
  specifications/transport/README.md
  specifications/audio/README.md
  specifications/security/README.md
)

for berkas in "${FILE_WAJIJ[@]}"; do
  [[ -f "$berkas" ]] || catat_gagal "file wajib tidak ada: $berkas"
done

# 2. Jumlah ADR minimal.
JUMLAH_ADR=$(find docs/adr -maxdepth 1 -name '[0-9][0-9][0-9][0-9]-*.md' -type f | wc -l)
if [[ "$JUMLAH_ADR" -lt 15 ]]; then
  catat_gagal "ADR kurang dari 15 (ditemukan: $JUMLAH_ADR)"
fi

# 3. Tautan Markdown internal. Tiap tautan diresolve relatif terhadap
#    direktori file yang memuatnya, bukan terhadap root repository.
while IFS= read -r baris; do
  [[ -z "$baris" ]] && continue
  berkas_source="${baris%%:*}"
  isi="${baris#*:}"

  while IFS= read -r tautan; do
    [[ -z "$tautan" ]] && continue
    target="$(dirname "$berkas_source")/$tautan"
    if [[ ! -e "$target" ]]; then
      catat_gagal "tautan internal rusak di $berkas_source -> $tautan"
    fi
  done < <(printf '%s\n' "$isi" \
    | grep -oE '\]\([^)]+\)' \
    | sed -E 's/^\]\(//; s/\)$//' \
    | cut -d'#' -f1 \
    | grep -vE '^(https?://|mailto:)' \
    | sort -u)
done < <(grep -rnE '\]\([^)]+\)' --include='*.md' . 2>/dev/null)

# 4. Karakter asing yang tidak sengaja masuk (CJK/Hangul) di dokumen Indonesia.
if grep -rIlP '[\x{4E00}-\x{9FFF}\x{AC00}-\x{D7AF}]' --include='*.md' . 2>/dev/null | grep -q .; then
  catat_gagal "ditemukan karakter CJK/Hangul di dokumentasi bahasa Indonesia"
fi

if [[ "$GAGAL" -eq 0 ]]; then
  echo "OK: struktur repository dan tautan internal valid ($JUMLAH_ADR ADR)."
  echo "Catatan: ini bukan bukti build atau tes perangkat."
  exit 0
fi

exit 1
