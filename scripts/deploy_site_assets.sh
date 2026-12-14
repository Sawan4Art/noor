#!/usr/bin/env bash
# نشر أصول تنزيل الموقع بعد كل إصدار — خطوتان:
# ١) أجزاءُ الـ APK كوميتَ جذرٍ واحدٍ على فرع site-assets يُستبدل بالكامل
#    مع كل إصدارٍ (بلا تاريخٍ يتضخّم) فتُخدَم من raw.githubusercontent.com —
#    CDN مجهولٌ لا بوابةَ تحقُّقٍ فيه تحجز github.com للحسابات المسجَّلة دخولاً
#    (درس لقطة الشاشة «الزر بيبقى واقف عند صفحة التحقق بخطوتين»)
# ٢) docs/version.json على main (بصمة SHA-256 وحجمٌ وروابط الأجزاء) —
#    الصفحة تقرؤها وتجمّع الأجزاء وتتحقق قبل إعطاء الملف للمتصفح
# الاستعمال: deploy_site_assets.sh <version> <versionCode> <apk-path> [parts-only]
set -euo pipefail

VER="${1:?الإصدار مطلوب}"
CODE="${2:?versionCode مطلوب}"
APK="${3:?مسار الـ APK مطلوب}"
MODE="${4:-full}"
BRANCH="site-assets"

# لا ننشر أجزاء APK أو بيان موقعٍ من إصدارٍ مختلف عن كود البناء.
CHECKOUT_VER=$(grep -m1 -E 'versionName *= *"' app/build.gradle.kts | sed -E 's/.*versionName *= *"([^"]+)".*/\\1/')
CHECKOUT_CODE=$(grep -oE 'versionCode *= *[0-9]+' app/build.gradle.kts | head -1 | grep -oE '[0-9]+')
if [ "$CHECKOUT_VER" != "$VER" ] || [ "$CHECKOUT_CODE" != "$CODE" ]; then
  echo "إصدار البناء ($VER/$CODE) لا يطابق Gradle ($CHECKOUT_VER/$CHECKOUT_CODE)"
  exit 1
fi
BUILD_COMMIT=$(git rev-parse HEAD)
git fetch origin main
MAIN_VER=$(git show origin/main:app/build.gradle.kts | grep -m1 -E 'versionName *= *"' | sed -E 's/.*versionName *= *"([^"]+)".*/\1/')
MAIN_CODE=$(git show origin/main:app/build.gradle.kts | grep -oE 'versionCode *= *[0-9]+' | head -1 | grep -oE '[0-9]+')
if [ "$MAIN_VER" != "$VER" ] || [ "$MAIN_CODE" != "$CODE" ] ||
   ! git diff --quiet "$BUILD_COMMIT" origin/main -- app/ CHANGELOG.md scripts/ .github/workflows/build-release.yml; then
  echo "main تغيّر بعد بناء APK ($MAIN_VER/$MAIN_CODE)؛ أوقف نشر ملف قديم"
  exit 1
fi

OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
python3 "$(dirname "$0")/build_site_assets.py" "$VER" "$CODE" "$APK" "$OUT"

# ١) أجزاء التحميل — كوميتٌ جذرٌ واحدٌ على الفرع المستقل
# الهوية صريحةٌ هنا — checkout@v4 لا يضبط هويةَ الكاتب فcommit-tree
# يموت بـ «empty ident name» (درس run 183)
GIT_DIR_ABS="$(git rev-parse --absolute-git-dir)"
cd "$OUT"
export GIT_DIR="$GIT_DIR_ABS" GIT_WORK_TREE="$OUT" GIT_INDEX_FILE="$OUT.index"
git read-tree --empty
git update-index --add parts/*
TREE="$(git write-tree)"
COMMIT="$(git -c user.name="noor-bot" -c user.email="actions@users.noreply.github.com" \
  commit-tree "$TREE" -m "أصول تنزيل الموقع — أجزاء APK v${VER} للتحميل المباشر بلا بوابة جت هب")"
# الدفع وما زال GIT_DIR حياً — الدفع من المجلد المؤقت بلا GIT_DIR موتٌ مؤكد
git push origin "${COMMIT}:refs/heads/${BRANCH}" --force
echo "نُشرت الأجزاء على ${BRANCH} (${COMMIT})"
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE
cd "$GIT_DIR_ABS/.."

# الأجزاء تُنسخ إلى docs/parts بعد checkout على main في كل محاولة،
# حتى لا يمحو git checkout الأجزاء الجديدة قبل إضافتها إلى commit.
[ "$MODE" = "parts-only" ] && exit 0

# ٢) نسخة الصفحة على main — مع إعادة محاولةٍ لو تقدّم main أثناء البناء
for i in 1 2 3; do
  git fetch origin main
  MAIN_VER=$(git show origin/main:app/build.gradle.kts | grep -m1 -E 'versionName *= *"' | sed -E 's/.*versionName *= *"([^"]+)".*/\1/')
  MAIN_CODE=$(git show origin/main:app/build.gradle.kts | grep -oE 'versionCode *= *[0-9]+' | head -1 | grep -oE '[0-9]+')
  if [ "$MAIN_VER" != "$VER" ] || [ "$MAIN_CODE" != "$CODE" ] ||
     ! git diff --quiet "$BUILD_COMMIT" origin/main -- app/ CHANGELOG.md scripts/ .github/workflows/build-release.yml; then
    echo "main تقدّم أو تغيّر مصدره أثناء البناء ($MAIN_VER/$MAIN_CODE) — لا نكتب بياناً قديماً"
    exit 1
  fi
  git checkout -B main origin/main
  rm -rf docs/parts
  mkdir -p docs/parts
  cp "$OUT"/parts/* docs/parts/
  cp "$OUT/version.json" docs/version.json
  git add docs/version.json docs/parts
  if git diff --cached --quiet; then
    echo "نسخة الموقع محدَّثةٌ أصلاً — لا تغيير"
    exit 0
  fi
  git -c user.name="noor-bot" -c user.email="actions@users.noreply.github.com" \
    commit -m "نسخة الموقع v${VER} — الأجزاء وversion.json تتبع آخر إصدار [skip ci]"
  if git push origin main; then
    echo "نُشرت نسخة الموقع $VER ($CODE)"
    exit 0
  fi
  echo "الدفعة تعارضت — إعادة المحاولة $i بعد ١٠ ثوانٍ"
  sleep 10
done
echo "تعذّر نشر نسخة الصفحة على main — الأجزاء نُشرت والتحميل يعمل منها"
