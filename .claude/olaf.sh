#!/usr/bin/env bash
# AI Olaf Team'i bulut oturumlarında kurar ve öğrenilmiş hafızayı oturumlar arasında taşır.
#   olaf.sh setup   .olaf/ yoksa kurar, kayıtlı hafızayı geri yükler
#   olaf.sh save    bu oturumda değişen hafızayı ortak klasöre yazar
#   olaf.sh hook    SessionStart kancası: yalnızca bulutta setup çalıştırır, oturumu asla durdurmaz
# .olaf/ commit edilmez; bulut kapsayıcısı her seferinde sıfırdan geldiği için bu betik gerekir.
set -euo pipefail

OLAF_REF="${OLAF_REF:-v2.7.0}"   # Yeni Olaf sürümüne geçmek için bu etiketi değiştirin
OLAF_REPO="https://github.com/cemserdar/ai-olaf-team"
OLAF_HOME="${AI_OLAF_TEAM_DIR:-$HOME/ai-olaf-team}"
DEFAULT_ARGS=(--ide "agents,claude" --profile mobile --add devops)

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OLAF="$ROOT/.olaf"
STORE="${OLAF_STORE:-/mnt/project-files/olaf}"
BASE="$OLAF/.synced"             # Son eşitlenen hâl: iki oturumun birbirini ezmesini yakalar
SYNC=(config learned-skills memory custom specs)

store_ready() { [ -d "$(dirname "$STORE")/" ]; }

# post-commit kancası bu satırları her commit'te değiştirir; hafıza değişikliği sayılmaz
normalized() { grep -vE 'Son Commit ID:|Son Commit Mesajı:|Son Değişiklik Tarihi:' "$1" || true; }
same() { [ -f "$1" ] && [ -f "$2" ] && [ "$(normalized "$1")" = "$(normalized "$2")" ]; }

list_files() {   # $1 altındaki taşınacak dosyalar, göreli yollarla
    local item
    for item in "${SYNC[@]}"; do
        [ -e "$1/$item" ] || continue
        (cd "$1" && find "$item" -type f ! -path 'custom/backup/*' ! -name '*.flag' ! -name '*.tmp' ! -name '*.olaf-tmp')
    done
}

copy() { mkdir -p "$(dirname "$2")"; cp -f "$1" "$2"; }

restore() {
    local rel
    list_files "$STORE" | while IFS= read -r rel; do
        copy "$STORE/$rel" "$OLAF/$rel"
    done
}

mark_synced() {
    local rel
    rm -rf -- "${BASE:?}"
    mkdir -p "$BASE"
    list_files "$OLAF" | while IFS= read -r rel; do copy "$OLAF/$rel" "$BASE/$rel"; done
}

setup() {
    if [ -f "$OLAF/OLAF.md" ] && [ -f "$OLAF/version" ]; then
        echo "AI Olaf Team zaten kurulu ($(sed -n 's/^version=//p' "$OLAF/version"))."
        return 0
    fi
    if [ ! -d "$OLAF_HOME/base-agents" ]; then
        git clone --quiet --depth 1 --branch "$OLAF_REF" -c advice.detachedHead=false "$OLAF_REPO" "$OLAF_HOME"
    fi
    local args=("${DEFAULT_ARGS[@]}") log
    mkdir -p "$OLAF"
    if store_ready && [ -f "$STORE/config" ]; then
        # Kayıtlı profil, model ve köprü seçimleri varsayılanların önüne geçer
        cp -f "$STORE/config" "$OLAF/config"
        args=()
    fi
    log="$(mktemp)"
    if ! (cd "$ROOT" && AI_OLAF_TEAM_DIR="$OLAF_HOME" bash "$OLAF_HOME/scripts/olaf-init.sh" ${args[@]+"${args[@]}"}) >"$log" 2>&1; then
        tail -n 20 "$log" >&2
        return 1
    fi
    if store_ready && [ -d "$STORE/learned-skills" ]; then
        restore
        # olaf-init bu bayrağı her kurulumda yeniden koyar; eğitim ortak klasörden geldi
        rm -f -- "$OLAF/memory/TRAINING_REQUIRED.flag"
    fi
    mark_synced
    echo "AI Olaf Team $(sed -n 's/^version=//p' "$OLAF/version") kuruldu. Protokol: .olaf/OLAF.md"
}

save() {
    [ -f "$OLAF/OLAF.md" ] || { echo "Olaf kurulu değil: önce 'bash .claude/olaf.sh setup'." >&2; return 1; }
    store_ready || { echo "Ortak klasör yok ($STORE); hafıza yalnızca bu makinede kalır." >&2; return 1; }
    local rel saved=0 conflicts=0
    while IFS= read -r rel; do
        if same "$OLAF/$rel" "$BASE/$rel" && [ -f "$STORE/$rel" ]; then continue; fi
        if [ -f "$STORE/$rel" ] && ! same "$STORE/$rel" "$BASE/$rel" && ! same "$STORE/$rel" "$OLAF/$rel"; then
            echo "ÇAKIŞMA: $rel başka bir oturumda da değişmiş, yazılmadı. $STORE/$rel ile birleştirip o dosyayı $BASE/$rel üzerine kopyalayın, sonra yeniden kaydedin." >&2
            conflicts=$((conflicts + 1))
            continue
        fi
        copy "$OLAF/$rel" "$STORE/$rel"
        copy "$OLAF/$rel" "$BASE/$rel"
        saved=$((saved + 1))
    done < <(list_files "$OLAF")
    echo "$saved hafıza dosyası kaydedildi: $STORE"
    [ "$conflicts" -eq 0 ]
}

case "${1:-setup}" in
    setup) setup ;;
    save) save ;;
    hook)
        [ "${CLAUDE_CODE_REMOTE:-}" = "true" ] || exit 0
        # Alt süreç: `if setup` yazılsa set -e fonksiyonun içinde devre dışı kalırdı
        bash "${BASH_SOURCE[0]}" setup 2>&1 || echo "AI Olaf Team kurulamadı; elle deneyin: bash .claude/olaf.sh setup"
        ;;
    *) echo "Kullanım: bash .claude/olaf.sh [setup|save]" >&2; exit 2 ;;
esac
