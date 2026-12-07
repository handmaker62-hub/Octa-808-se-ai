package com.example.data

data class LegalSection(
    val clauseNumber: String,
    val title: String,
    val body: String
)

data class LegalEntityInfo(
    val id: String,
    val displayName: String,
    val legalEntityName: String,
    val roleTitle: String,
    val licenseName: String,
    val licenseBadge: String,
    val copyrightNotice: String,
    val summary: String,
    val legalSections: List<LegalSection>,
    val fullLegalText: String
)

object LegalEntitiesCatalog {

    val entities: List<LegalEntityInfo> = listOf(
        LegalEntityInfo(
            id = "octa_808",
            displayName = "Octa 808",
            legalEntityName = "Octa 808 Studio",
            roleTitle = "Pengembang Utama & Arsitek Octa 808 SE AI",
            licenseName = "Octa 808 Proprietary End-User License Agreement (EULA v1.0)",
            licenseBadge = "EULA v1.0 • Proprietary",
            copyrightNotice = "Hak Cipta © 2026 Octa 808. Seluruh hak dilindungi undang-undang.",
            summary = "Octa 808 bertanggung jawab atas desain produk, antarmuka pengguna, arsitektur aplikasi Android, pengelolaan preferensi lokal, serta integrasi mesin pencari AI Octa 808 SE AI.",
            legalSections = listOf(
                LegalSection(
                    clauseNumber = "Pasal 1",
                    title = "Pemberian Lisensi Pengguna Akhir (EULA)",
                    body = "Octa 808 memberikan kepada Anda lisensi terbatas, non-eksklusif, tidak dapat dipindahtangankan, dan dapat dicabut sewaktu-waktu untuk menginstal serta menggunakan aplikasi perangkat lunak Octa 808 SE AI pada perangkat Android yang Anda miliki atau kendalikan untuk penggunaan pribadi maupun profesional yang sah."
                ),
                LegalSection(
                    clauseNumber = "Pasal 2",
                    title = "Hak Kekayaan Intelektual & Pembatasan",
                    body = "Seluruh kode sumber khusus aplikasi, desain visual Obsidian Prism, tata letak antarmuka, nama aplikasi 'Octa 808 SE AI', serta aset grafis orisinal merupakan kekayaan intelektual Octa 808 (kecuali komponen pihak ketiga yang tunduk pada lisensinya masing-masing). Anda dilarang melakukan dekompilasi, rekayasa balik, pembongkaran kode biner, atau mendistribusikan ulang paket aplikasi yang telah dimodifikasi tanpa persetujuan tertulis dari Octa 808."
                ),
                LegalSection(
                    clauseNumber = "Pasal 3",
                    title = "Tata Kelola Data & Privasi Lokal",
                    body = "Preferensi tampilan dan gaya respons AI disimpan secara lokal di perangkat menggunakan Jetpack DataStore. Percakapan sesi aktif diproses melalui layanan inferensi AI yang terhubung dan tidak dijual kepada pihak ketiga. Pengguna bertanggung jawab untuk tidak mengirimkan informasi rahasia sensitif, kredensial, atau data pribadi pihak lain tanpa izin."
                ),
                LegalSection(
                    clauseNumber = "Pasal 4",
                    title = "Penafian Jaminan & Batasan Tanggung Jawab",
                    body = "Aplikasi Octa 808 SE AI disediakan 'SEBAGAIMANA ADANYA' ('AS IS') dan 'SEBAGAIMANA TERSEDIA' ('AS AVAILABLE') tanpa jaminan apa pun, baik tersurat maupun tersirat, termasuk keakuratan absolut keluaran AI. Octa 808 tidak bertanggung jawab atas kerugian tidak langsung, insidental, atau konsekuensial yang timbul akibat ketergantungan penuh pada hasil respons AI."
                )
            ),
            fullLegalText = """
OCTA 808 END-USER LICENSE AGREEMENT (EULA v1.0)
Entitas Hukum: Octa 808 Studio
Produk: Aplikasi Octa 808 SE AI (Android)
Hak Cipta © 2026 Octa 808. Seluruh hak cipta dilindungi.

1. LISENSI PENGGUNAAN
Octa 808 memberikan lisensi non-eksklusif dan tidak dapat dialihkan kepada pengguna akhir untuk menjalankan aplikasi Octa 808 SE AI pada perangkat Android yang kompatibel sesuai hukum yang berlaku.

2. KEPEMILIKAN & PEMBATASAN
Seluruh antarmuka, logika integrasi aplikasi, ikonografi kustom, dan dokumen pendukung merupakan milik Octa 808, dengan tetap menghormati lisensi pihak ketiga (Google, Microsoft, Samsung, dan OpenAI/ChatGPT) sebagaimana tercantum dalam dokumentasi hukum masing-masing.

3. PENAFIAN HASIL AI
Respons yang dihasilkan oleh sistem kecerdasan buatan bersifat informatif dan dapat mengandung ketidakakuratan. Pengguna wajib memverifikasi informasi kritis (medis, hukum, keuangan, atau keselamatan) secara mandiri.

4. BATASAN TANGGUNG JAWAB
Sejauh diizinkan oleh peraturan perundang-undangan yang berlaku, Octa 808 tidak menanggung kerugian langsung maupun tidak langsung yang timbul dari penggunaan atau ketidakmampuan menggunakan aplikasi ini.
            """.trimIndent()
        ),
        LegalEntityInfo(
            id = "google",
            displayName = "Google",
            legalEntityName = "Google LLC",
            roleTitle = "Penyedia Platform Android, Jetpack Compose, Gemini AI & Firebase",
            licenseName = "Apache License 2.0 & Google APIs / Firebase Terms of Service",
            licenseBadge = "Apache-2.0 • Google ToS",
            copyrightNotice = "Hak Cipta © Google LLC. Android, Gemini, Jetpack Compose, dan Firebase adalah merek dagang Google LLC.",
            summary = "Google menyediakan sistem operasi Android, pustaka Jetpack Compose, Material Design 3, Firebase AI Logic (Google Gemini), Firebase Auth, serta Cloud Firestore.",
            legalSections = listOf(
                LegalSection(
                    clauseNumber = "Pasal 1",
                    title = "Lisensi Komponen Sumber Terbuka (Apache License 2.0)",
                    body = "Pustaka AndroidX, Jetpack Compose, Material Components, Coil/Kotlin extensions terkait ekosistem Android, serta Firebase Android SDK yang digunakan dalam aplikasi ini didistribusikan di bawah ketentuan Apache License, Version 2.0. Pengguna berhak menggunakan dan mendistribusikan sesuai ketentuan pemberitahuan hak cipta, lisensi paten, dan berkas NOTICE resmi."
                ),
                LegalSection(
                    clauseNumber = "Pasal 2",
                    title = "Ketentuan Layanan Google API & Firebase",
                    body = "Akses ke layanan autentikasi dan penyimpanan data Cloud Firestore tunduk pada Google APIs Terms of Service, Firebase Service Terms, dan Kebijakan Penggunaan yang Dapat Diterima (Acceptable Use Policy)."
                ),
                LegalSection(
                    clauseNumber = "Pasal 3",
                    title = "Kebijakan Penggunaan Platform & Keamanan",
                    body = "Pengguna dilarang memanfaatkan layanan cloud untuk konten berbahaya, melanggar hukum, pelanggaran hak cipta, maupun serangan siber sesuai ketentuan layanan Google Cloud & Firebase."
                ),
                LegalSection(
                    clauseNumber = "Pasal 4",
                    title = "Atribusi Merek Dagang",
                    body = "Google, Android, Google Play, Firebase, dan Jetpack Compose adalah merek dagang atau merek dagang terdaftar milik Google LLC di Amerika Serikat dan negara lain. Pengembang aplikasi ini mematuhi pedoman atribusi dan tidak menyatakan dukungan resmi selain penggunaan SDK yang sah."
                )
            ),
            fullLegalText = """
GOOGLE LLC — LISENSI & DOKUMENTASI HUKUM KOMPONEN ANDROID & FIREBASE
Entitas: Google LLC (1600 Amphitheatre Parkway, Mountain View, CA 94043, USA)

A. APACHE LICENSE, VERSION 2.0 (RINGKASAN NASKAH RESMI)
Licensed under the Apache License, Version 2.0 (the "License");
you may not use these files except in compliance with the License.
You may obtain a copy of the License at:
    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License.

B. GOOGLE APIS & FIREBASE TERMS
Penggunaan layanan Firebase Authentication dan Cloud Firestore tunduk pada:
- Google APIs Terms of Service
- Google Cloud / Firebase Terms of Service

C. PEMBERITAHUAN MEREK DAGANG
"Google", "Android", dan "Firebase" adalah merek dagang milik Google LLC.
            """.trimIndent()
        ),
        LegalEntityInfo(
            id = "microsoft",
            displayName = "Microsoft",
            legalEntityName = "Microsoft Corporation",
            roleTitle = "Ekosistem Teknologi, Standar Perangkat Lunak Terbuka & Komputasi",
            licenseName = "MIT License (Microsoft Open Source) & Microsoft Services / Software Terms",
            licenseBadge = "MIT • Microsoft Terms",
            copyrightNotice = "Hak Cipta © Microsoft Corporation. Microsoft adalah merek dagang terdaftar Microsoft Corporation.",
            summary = "Mencakup lisensi komponen perangkat lunak terbuka dan standar ekosistem Microsoft yang dirujuk, beserta ketentuan hukum merek dagang dan layanan perangkat lunak Microsoft.",
            legalSections = listOf(
                LegalSection(
                    clauseNumber = "Pasal 1",
                    title = "Lisensi MIT untuk Komponen Sumber Terbuka",
                    body = "Perangkat lunak, spesifikasi antarmuka, pustaka pengembang, dan sumber daya terbuka yang dirilis oleh Microsoft Corporation umumnya menggunakan Lisensi MIT. Lisensi ini mengizinkan penggunaan, penyalinan, modifikasi, penggabungan, dan distribusi secara bebas dengan syarat menyertakan pemberitahuan hak cipta dan izin ini pada seluruh salinan."
                ),
                LegalSection(
                    clauseNumber = "Pasal 2",
                    title = "Ketentuan Lisensi Perangkat Lunak & Layanan Microsoft",
                    body = "Setiap penggunaan layanan cloud, API pengembang, atau produk perangkat lunak komersial milik Microsoft tunduk pada Microsoft Services Agreement (MSA), Microsoft Product Terms, dan ketentuan privasi Microsoft Privacy Statement."
                ),
                LegalSection(
                    clauseNumber = "Pasal 3",
                    title = "Pemberitahuan Kekayaan Intelektual & Merek Dagang",
                    body = "Nama 'Microsoft' serta merek produk atau layanan terkait merupakan merek dagang terdaftar milik Microsoft Corporation di Amerika Serikat dan yurisdiksi lain. Pengakuan kontribusi dan referensi ekosistem di dalam aplikasi Octa mematuhi Pedoman Penggunaan Merek Dagang Microsoft (Microsoft Trademark & Brand Guidelines)."
                ),
                LegalSection(
                    clauseNumber = "Pasal 4",
                    title = "Penafian Jaminan (MIT No-Warranty Clause)",
                    body = "PERANGKAT LUNAK DISEDIAKAN 'SEBAGAIMANA ADANYA', TANPA JAMINAN APA PUN, BAIK TERSURAT MAUPUN TERSIRAT, TERMASUK NAMUN TIDAK TERBATAS PADA JAMINAN KELAYAKAN JUAL, KESESUAIAN UNTUK TUJUAN TERTENTU, DAN NON-PELANGGARAN."
                )
            ),
            fullLegalText = """
MICROSOFT CORPORATION — LISENSI & DOKUMENTASI HUKUM
Entitas: Microsoft Corporation (One Microsoft Way, Redmond, WA 98052, USA)

A. THE MIT LICENSE (MICROSOFT OPEN SOURCE COMPONENTS)
Copyright (c) Microsoft Corporation.

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

B. KETENTUAN HUKUM & MEREK DAGANG
"Microsoft" adalah merek dagang terdaftar Microsoft Corporation. Seluruh produk komersial Microsoft tetap tunduk pada Microsoft Services Agreement dan Product Terms.
            """.trimIndent()
        ),
        LegalEntityInfo(
            id = "samsung",
            displayName = "Samsung",
            legalEntityName = "Samsung Electronics Co., Ltd.",
            roleTitle = "Ekosistem Perangkat Keras Android, Adaptasi Layar & Standar Kompatibilitas",
            licenseName = "Apache License 2.0 / BSD-3-Clause & Samsung Developer SDK Terms",
            licenseBadge = "Apache-2.0 • Samsung SDK",
            copyrightNotice = "Hak Cipta © Samsung Electronics Co., Ltd. Samsung dan Galaxy adalah merek dagang Samsung Electronics Co., Ltd.",
            summary = "Menjelaskan lisensi terbuka ekstensi kompatibilitas Android/perangkat Samsung serta ketentuan hukum merek dagang dan dukungan ekosistem perangkat Samsung Galaxy.",
            legalSections = listOf(
                LegalSection(
                    clauseNumber = "Pasal 1",
                    title = "Lisensi Komponen Terbuka Samsung Android",
                    body = "Komponen perangkat lunak terbuka dan ekstensi kompatibilitas Android yang dipublikasikan oleh Samsung Electronics Co., Ltd. tunduk pada Apache License 2.0 atau BSD 3-Clause License sesuai berkas lisensi masing-masing modul."
                ),
                LegalSection(
                    clauseNumber = "Pasal 2",
                    title = "Ketentuan Pengembang & Kompatibilitas Perangkat",
                    body = "Penggunaan SDK pengembang Samsung, fitur optimalisasi layar adaptif (termasuk perangkat tablet dan layar lipat), serta integrasi sistem perangkat tunduk pada Samsung Developers Terms of Service dan Samsung Software License Agreement."
                ),
                LegalSection(
                    clauseNumber = "Pasal 3",
                    title = "Pemberitahuan Merek Dagang & Perangkat Keras",
                    body = "'Samsung', 'Samsung Galaxy', 'One UI', dan 'Samsung Knox' adalah merek dagang terdaftar milik Samsung Electronics Co., Ltd. Aplikasi Octa dirancang untuk berjalan secara kompatibel di berbagai perangkat Android termasuk perangkat Samsung tanpa mengubah jaminan perangkat keras pabrikan."
                ),
                LegalSection(
                    clauseNumber = "Pasal 4",
                    title = "Pembatasan Tanggung Jawab Ekosistem Perangkat",
                    body = "Samsung Electronics Co., Ltd. tidak memberikan jaminan atas keakuratan konten pihak ketiga yang ditampilkan di dalam aplikasi. Segala permasalahan tingkat sistem operasi atau perangkat keras tetap tunduk pada garansi resmi perangkat Samsung yang bersangkutan."
                )
            ),
            fullLegalText = """
SAMSUNG ELECTRONICS CO., LTD. — LISENSI & DOKUMENTASI HUKUM
Entitas: Samsung Electronics Co., Ltd. (129, Samsung-ro, Yeongtong-gu, Suwon-si, Gyeonggi-do, Republic of Korea)

A. LISENSI PERANGKAT LUNAK TERBUKA (APACHE-2.0 / BSD-3-CLAUSE)
Komponen sumber terbuka terkait ekosistem Android Samsung tersedia di bawah Apache License 2.0 dan BSD 3-Clause License, yang mewajibkan penyertaan pemberitahuan hak cipta dan penafian jaminan tanpa modifikasi atribusi asal.

B. SAMSUNG DEVELOPER & COMPATIBILITY TERMS
Kepatuhan tata letak adaptif, edge-to-edge WindowInsets, dan kompatibilitas perangkat bergerak/tablet mengacu pada standar pengembang Android dan ketentuan ekosistem Samsung Developers.

C. PEMBERITAHUAN MEREK DAGANG
"Samsung", "Galaxy", dan "One UI" adalah merek dagang terdaftar milik Samsung Electronics Co., Ltd. Tidak ada klaim kepemilikan merek Samsung oleh Octa 808.
            """.trimIndent()
        ),
        LegalEntityInfo(
            id = "chatgpt",
            displayName = "Chat GPT",
            legalEntityName = "OpenAI OpCo, LLC",
            roleTitle = "Kolaborator Ekosistem & Referensi Kecerdasan Buatan (ChatGPT)",
            licenseName = "MIT License (OpenAI Open Source) & OpenAI Terms of Use / Brand Guidelines",
            licenseBadge = "MIT • OpenAI Terms",
            copyrightNotice = "Hak Cipta © OpenAI OpCo, LLC. ChatGPT dan OpenAI adalah merek dagang OpenAI OpCo, LLC.",
            summary = "Mencakup lisensi komponen standar terbuka terkait dan ketentuan merek dagang Chat GPT dalam atribusi kolaborasi ekosistem teknologi AI modern.",
            legalSections = listOf(
                LegalSection(
                    clauseNumber = "Pasal 1",
                    title = "Lisensi Sumber Terbuka (MIT License)",
                    body = "Pustaka pengembang, spesifikasi antarmuka terbuka, serta alat bantu sumber terbuka yang diterbitkan oleh OpenAI dilisensikan di bawah MIT License, yang memperbolehkan penggunaan dan integrasi secara bebas dengan mencantumkan pemberitahuan hak cipta asli."
                ),
                LegalSection(
                    clauseNumber = "Pasal 2",
                    title = "Ketentuan Penggunaan & Kebijakan Layanan OpenAI",
                    body = "Akses layanan, pemrosesan prompt, dan batasan penggunaan teknologi ChatGPT/OpenAI API diatur oleh OpenAI Terms of Use dan OpenAI Usage Policies. Pengguna dilarang menggunakan sistem untuk tindakan ilegal, penipuan otomatis, atau pelanggaran hak pihak ketiga."
                ),
                LegalSection(
                    clauseNumber = "Pasal 3",
                    title = "Transparansi Output & Kebijakan Konten",
                    body = "Berdasarkan standar kepatuhan AI modern, respons percakapan yang dihasilkan model bahasa besar bersifat probabilistik. Pengguna dianjurkan meninjau ulang hasil keluaran sebelum digunakan untuk pengambilan keputusan penting."
                ),
                LegalSection(
                    clauseNumber = "Pasal 4",
                    title = "Atribusi Merek Dagang OpenAI & ChatGPT",
                    body = "'ChatGPT', 'GPT', dan 'OpenAI' adalah merek dagang atau merek layanan milik OpenAI OpCo, LLC. Pencantuman nama Chat GPT dalam dokumentasi Octa mengikuti OpenAI Brand Guidelines untuk atribusi informasi dan transparansi entitas yang terlibat."
                )
            ),
            fullLegalText = """
CHAT GPT (OPENAI OPCO, LLC) — LISENSI & DOKUMENTASI HUKUM
Entitas: OpenAI OpCo, LLC (3180 18th St, San Francisco, CA 94110, USA)

A. MIT LICENSE (OPENAI OPEN-SOURCE TOOLS & SPECIFICATIONS)
Copyright (c) OpenAI

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.

B. OPENAI TERMS OF USE & BRAND GUIDELINES
Penggunaan layanan dan merek ChatGPT tunduk pada OpenAI Terms of Use, Usage Policies, serta Brand Guidelines. "ChatGPT" dan "OpenAI" merupakan merek dagang milik OpenAI OpCo, LLC.
            """.trimIndent()
        )
    )

    fun findById(id: String): LegalEntityInfo? = entities.firstOrNull { it.id == id }
}
