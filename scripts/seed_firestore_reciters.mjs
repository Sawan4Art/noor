/**
 * One-time Firestore catalog seeder. Run in Google Cloud Shell after
 * selecting the Firebase project and authenticating with an account that
 * has Firestore write access:
 *   npm install firebase-admin
 *   gcloud config set project noor-muslim-23baa
 *   node scripts/seed_firestore_reciters.mjs
 *
 * This writes metadata and verified directory roots only, never audio files.
 */
import { applicationDefault, initializeApp } from "firebase-admin/app";
import { FieldValue, getFirestore } from "firebase-admin/firestore";

const projectId = process.env.GCLOUD_PROJECT || "noor-muslim-23baa";
initializeApp({ credential: applicationDefault(), projectId });
const db = getFirestore();

const reciters = [
  ["abdelbaset","عبد الباسط عبد الصمد","مصر","Abdul_Basit_Murattal_192kbps"],
  ["minshawi","محمد صديق المنشاوي","مصر","Minshawy_Murattal_128kbps"],
  ["minshawi_mujawwad","المنشاوي المجود","مصر","Minshawy_Mujawwad_192kbps"],
  ["husary","محمود خليل الحصري","مصر","Husary_128kbps"],
  ["husary_mujawwad","الحصري المجود","مصر","Husary_128kbps_Mujawwad"],
  ["al_banna","محمود علي البنا","مصر","mahmoud_ali_al_banna_32kbps"],
  ["tablaway","محمد محمود الطبلاوي","مصر","Mohammad_al_Tablaway_128kbps"],
  ["jibreel","محمد جبريل","مصر","Muhammad_Jibreel_128kbps"],
  ["neana","أحمد نعينع","مصر","Ahmed_Neana_128kbps"],
  ["hajjaj","علي حجاج السويسي","مصر","Ali_Hajjaj_AlSuesy_128kbps"],
  ["sudais","عبد الرحمن السديس","السعودية","Abdurrahmaan_As-Sudais_192kbps"],
  ["muaiqly","ماهر المعيقلي","السعودية","MaherAlMuaiqly128kbps"],
  ["qatami","ناصر القطامي","السعودية","Nasser_Alqatami_128kbps"],
  ["dossary","ياسر الدوسري","السعودية","Yasser_Ad-Dussary_128kbps"],
  ["alafasy","مشاري راشد العفاسي","الكويت","Alafasy_128kbps"],
  ["basfar","عبد الله بصفر","السعودية","Abdullah_Basfar_192kbps"],
  ["shaatree","أبو بكر الشاطري","السعودية","Abu_Bakr_Ash-Shaatree_128kbps"],
  ["ajamy","أحمد بن علي العجمي","السعودية","ahmed_ibn_ali_al_ajamy_128kbps"],
  ["ghamdi","سعد الغامدي","السعودية","Ghamadi_40kbps"],
  ["hani_rifai","هاني الرفاعي","السعودية","Hani_Rifai_192kbps"],
  ["hudhaify","علي الحذيفي","السعودية","Hudhaify_128kbps"],
  ["ibrahim_akhdar","إبراهيم الأخضر","السعودية","Ibrahim_Akhdar_32kbps"],
  ["ayyoub","محمد أيوب","السعودية","Muhammad_Ayyoub_128kbps"],
  ["shuraym","سعود الشريم","السعودية","Saood_ash-Shuraym_128kbps"],
  ["parhizgar","شهريار برهيزكار","إيران","Parhizgar_48kbps"],
  ["bukhatir","صلاح عبد الرحمن بو خاطر","الإمارات","Salaah_AbdulRahman_Bukhatir_128kbps"],
  ["muhsin_alqasim","محسن القاسم","السعودية","Muhsin_Al_Qasim_192kbps"],
  ["juhany","عبد الله عواد الجهني","السعودية","Abdullaah_3awwaad_Al-Juhaynee_128kbps"],
  ["ali_jaber","علي جابر","السعودية","Ali_Jaber_64kbps"],
  ["fares_abbad","فارس عباد","اليمن","Fares_Abbad_64kbps"],
];

if (reciters.length !== 30) throw new Error(`Expected 30 reciters, got ${reciters.length}`);
const batch = db.batch();
for (const [id, name, country, folder] of reciters) {
  const baseUrl = `https://everyayah.com/data/${folder}`;
  const ref = db.collection("reciters").doc(id);
  batch.set(ref, {
    name, country, source: "EveryAyah", folder, baseUrl,
    updatedAt: FieldValue.serverTimestamp(),
  }, { merge: true });
}
await batch.commit();
console.log(`Seeded ${reciters.length} reciters into ${projectId}/reciters.`);
console.log("No audio files were uploaded. Only validated directory metadata was written.");
