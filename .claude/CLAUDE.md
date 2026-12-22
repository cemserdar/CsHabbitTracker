# CsHabbitTracker

Kotlin ve Jetpack Compose ile yazılmış, verisini Room'da tutan çevrimdışı Android alışkanlık takibi uygulaması. Arayüz dili Türkçedir.

## AI Olaf Team

Bu projede [AI Olaf Team](https://github.com/cemserdar/ai-olaf-team) kullanılır. Dosyaları `.olaf/` altındadır ve git'e girmez.

- `.olaf/OLAF.md` yoksa önce depo kökünde `bash .claude/olaf.sh setup` çalıştır (bulutta). Kendi bilgisayarında kullanıcı `olaf-init` ile kurar.
- Kullanıcı `/pm`, `/spec`, `/review-all` gibi bir Olaf komutu yazarsa `.olaf/workflows/<komut>.md` dosyasını oku ve uygula. Komut menüde görünmese de geçerlidir. Mesajın geri kalanı komutun girdisidir.
- Kullanıcı `@mobile`, `@qa` gibi bir ajan adı yazarsa `.olaf/OLAF.md` içindeki yükleme sırasıyla o ajanın rolünü üstlen.
- Kullanıcının bir iş akışını veya ajanı çağırması, o işin gerektirdiği Olaf alt ajanlarını çalıştırma iznidir. `olaf-<ajan>` alt ajan türü oturumda yoksa rolü dosyalarından okuyarak kendin yürüt.
- `.olaf/learned-skills/`, `.olaf/memory/`, `.olaf/custom/` veya `.olaf/config` değiştiyse iş bitmeden `bash .claude/olaf.sh save` çalıştır. Aksi hâlde bulut oturumu kapanınca değişiklik kaybolur.

## Yayın

`.github/workflows/android-release.yml` her dala yapılan her push'ta kurulabilir bir APK derler; `main`'e yapılan push ayrıca herkese açık bir GitHub sürümü yayımlar. Cem APK'nın her seferinde otomatik derlenmesini istiyor: uygulamayı değiştiren commit'lere `[skip ci]` ekleme.
