# RubikLearning

App Android (Kotlin, Jetpack Compose) học giải rubik 3x3: bài học, thư viện công thức (F2L, OLL, PLL, COLL, WV),
luyện tập kiểu Leitner, giải khối từ màu tô tay, bấm giờ kiểu thi đấu, xoay tự do. Giao diện và ghi chú code bằng tiếng Việt.
Kiến trúc chi tiết: [ARCHITECTURE.md](ARCHITECTURE.md).

## Lệnh

```bash
scripts/test.sh            # unit test cả 3 module, chỉ in tóm tắt + test hỏng
scripts/test.sh domain     # một module: domain | data | app
scripts/test.sh --build    # test rồi build APK debug
./gradlew :app:installPreview   # bản tối ưu R8 ký key debug, để đánh giá độ mượt
./gradlew :app:assembleRelease  # APK phát hành; ký theo keystore.properties (không commit, không đọc nội dung)
```

- JDK: `scripts/test.sh` tự tìm JDK 21. Gọi `./gradlew` trực tiếp thì cần
  `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.
- `python3` hệ thống là 3.9, không có Pillow và không có `pip`. Khi cần Pillow (sinh icon): tạo venv bằng
  `/opt/homebrew/bin/python3.11 -m venv <thư mục tạm>` rồi `pip install pillow`.

## Cấu trúc

- `:domain` — Kotlin/JVM thuần (Gradle chặn import Android). Mô hình khối `domain/cube` (y hướng **xuống**,
  `Move.turns` theo chiều trục), `LastLayer`, `Facelets`, bộ giải `domain/solver`, `CompetitionTimer`, use case.
- `:data` — repository: assets JSON (`data/src/main/assets/algorithms.json`, `lessons.json`), DataStore.
- `:app` — `presentation/` (Compose + ViewModel, mỗi màn trong `feature/<tab>`), `di/AppContainer` (DI viết tay).
  Khối 3D dùng chung: `PlayerController` + `AnimatedCube` + `CubeScaffold`.

## Quy ước

- Thêm tính năng: model + interface repository + use case ở `:domain` → hiện thực ở `:data` → nối trong
  `AppContainer` / `AppViewModelFactory` → UI ở `feature/<tab>`. ViewModel chỉ gọi use case, một `StateFlow<UiState>`.
- **Dữ liệu công thức phải qua kiểm chứng**, không sửa tay rồi bỏ qua test. `ContentVerificationTest` chạy thử mọi
  công thức trên khối mô phỏng. Thêm công thức / setup: dùng các công cụ trong `data/src/test/.../content/`
  (`AlternativeAlgsTool` với `-Dalts.in/-Dalts.out` hoặc `-Dsetups.in/-Dsetups.out`; `CollWvImportTool`), chỉ chạy khi
  truyền tham số. F2L chính do `F2LCases` (domain) sinh. Cách dùng: ARCHITECTURE.md.
- Repo mẫu tham khảo (Rubik-Learner, dữ liệu gốc từ SpeedCubeDB) không có license: chỉ lấy chuỗi ký hiệu xoay đã kiểm
  chứng, không chép tên / ghi chú / cách trình bày.
- Icon app sinh bằng `tools/icon/make_icon.py` (cần Pillow); không sửa tay các file icon.
- `docs/` (code graph cũ) không commit.

## Cách làm việc với người dùng

- **Không chạy thử trên emulator và chụp màn hình** để kiểm tra giao diện (tốn token); người dùng tự test.
  Chỉ chạy `scripts/test.sh` (và `--build` khi sửa code app). Nói rõ phần giao diện nào cần người dùng tự thử.
- Nếu người dùng muốn xem cùng: mở emulator **có cửa sổ**
  `~/Library/Android/sdk/emulator/emulator -avd rubik_pixel -no-audio -no-boot-anim` (chạy nền), luôn dùng
  `adb -s emulator-5554` vì máy tính bảng của người dùng có thể đang cắm.
- Commit / push chỉ khi người dùng bảo. Commit message tiếng Việt. Push: `GIT_SSH_COMMAND="ssh -o BatchMode=yes" git push`
  (key SSH đã nạp Keychain). Remote: `git@github.com:hoangthanhlong13032000/RubikLearning.git`, nhánh `main`.
- macOS: `sed` không hỗ trợ `\b`; zsh không tách biến chứa cả lệnh lẫn tham số (`$ADB -s ...` phải viết trực tiếp).
