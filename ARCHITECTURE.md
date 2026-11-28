# Kiến trúc

App theo Clean Architecture, tách thành 3 module Gradle. Phụ thuộc chỉ đi **vào trong**:

```
:app (presentation + DI)  ──►  :data  ──►  :domain
         └───────────────────────────────►  :domain
```

| Module | Loại | Chứa gì | Không được phụ thuộc |
|---|---|---|---|
| `:domain` | Kotlin/JVM thuần | Mô hình khối (`domain/cube`), quy tắc phát công thức (`domain/player`), interface repository (`domain/settings`…), use case (`domain/usecase`) | Android, Compose, `:data`, `:app` |
| `:data` | Android library | Hiện thực các interface repository: assets JSON (thư viện, bài học), DataStore (cài đặt, tiến độ, hộp Leitner, lịch sử bấm giờ dạng JSON) | `:app` |
| `:app` | Android app | `presentation/` (Compose + ViewModel), `di/` (ghép các tầng) | — |

Vì `:domain` là module JVM thuần, Gradle chặn luôn việc lỡ tay import Android vào tầng nghiệp vụ.

## Trong `:app`

```
di/AppContainer.kt            composition root: tạo repository → use case
di/ViewModelFactories.kt      factory cho mọi ViewModel
presentation/
  navigation/                 6 tab, NavHost
  theme/                      Material 3, màu sticker
  components/cube/            Cube3DView (Canvas) + CubeProjection (toán chiếu thuần, có test)
  components/player/          AlgorithmPlayer (thanh phát công thức, không trạng thái)
  feature/<tab>/              mỗi tab: Screen (nối ViewModel) + Content (UI thuần) + ViewModel + UiState
```

Quy ước cho mỗi màn:
- **ViewModel** chỉ gọi use case, giữ một `StateFlow<UiState>` duy nhất. Không giữ `Context`, không import Compose.
- **Screen** lấy ViewModel và nối sự kiện; **Content** là composable thuần nhận state + lambda, để preview và test được.
- Animation quay lớp do UI chạy; khi xong UI gọi `onTurnFinished(turnId)` để ViewModel ghi lượt đó vào khối.

## Quy ước toạ độ khối

Giống CSS 3D để đối chiếu dễ với bản web tham khảo: x sang phải, **y hướng xuống**, z hướng về người nhìn.
`Move.turns` tính theo chiều trục, không theo chiều kim đồng hồ của ký hiệu (vd. `U` có `turns = -1`).

## Nội dung (thư viện công thức, bài học)

Nội dung là dữ liệu, không phải code: `data/src/main/assets/algorithms.json` và `lessons.json`, đọc qua
`ContentJson` (DTO riêng, rồi chuyển sang model domain). Mỗi trường hợp có `prefix` (vd. `z2` để mặt vàng lên trên)
và `mask` (nhóm ô được tô màu, xem `StickerMask`); tình huống được dựng bằng cách chạy ngược công thức.

`ContentVerificationTest` chạy thử **mọi** công thức trên khối mô phỏng trước khi build:
- OLL: giữ nguyên 2 tầng dưới, định hướng xong tầng trên; đủ 57 hình khác nhau; nhóm khớp số cạnh đã ngửa.
- PLL: giữ 2 tầng dưới, giải xong khối (cho phép lệch U); đủ 21 trường hợp khác nhau.
- Khoá nhận dạng (`LastLayer`) được kiểm tra cả hai chiều: cùng trường hợp nhìn từ hướng khác phải ra cùng khoá.

Sửa hay thêm công thức chỉ cần sửa JSON rồi chạy `./gradlew :data:testDebugUnitTest`.

**Nguồn công thức.** Công thức chính của OLL / PLL / 2 bước do tác giả app soạn; F2L do `F2LCases` sinh.
Phần lớn cách xoay thay thế (OLL, PLL, F2L khe trước-phải) lấy từ dữ liệu của repo mẫu Rubik-Learner
(vốn tổng hợp từ SpeedCubeDB) và **mọi cách đều qua công cụ kiểm chứng bên dưới**. Đối chiếu với nguồn này cũng xác nhận
số hiệu OLL 1–57 và tên PLL trong app khớp bảng chuẩn (không công thức nào của nguồn giải "nhầm số").
Trước khi phát hành app, nên xem lại điều khoản sử dụng của nguồn.

Thêm công thức thay thế cho OLL / PLL / F2L: ghi các dòng `id|công thức` vào một file rồi chạy
`./gradlew :data:testDebugUnitTest --tests '*AlternativeAlgsTool*' -Dalts.in=in.txt -Dalts.out=out.txt`.
Công cụ chạy thử từng công thức, tự nhận ra nó giải trường hợp nào (dùng `*F2L` / `*OLL` / `*PLL` khi chưa biết),
và chỉ giữ cách giải đúng (loại cách phá 2 tầng dưới, kết thúc với khối bị lật, hoặc trùng cách đã có).

**COLL và WV** được nhập từ dữ liệu repo mẫu bằng `CollWvImportTool` (luật kiểm chứng trong `ContentChecks`:
COLL phải định hướng và hoán vị xong 4 góc; WV phải đưa cặp cuối vào khe và định hướng xong tầng trên).

## Bộ giải (`domain/solver`)

- `Facelets` đọc 54 ô màu, báo lỗi dễ hiểu: thiếu ô, sai số lượng màu, viên không tồn tại, góc xoay sai, cạnh lật, hai viên đổi chỗ.
- `CfopSolver` giải như người: lật trắng xuống, chữ thập, 4 cặp F2L, OLL, PLL. Chữ thập và từng cặp F2L tìm bằng
  `MeetInTheMiddle` (tìm kiếm hai chiều trên vài viên cần theo dõi, tra bảng `MoveTable`); OLL / PLL lấy từ thư viện,
  ưu tiên cách xoay người học đã chọn, nên mỗi đoạn có tên và đúng công thức họ đang luyện. Trên JVM: trung bình ~55 lượt, ~60 ms mỗi khối.
- 41 trường hợp F2L trong thư viện được **sinh** bằng chính bộ tìm kiếm (`F2LCases`, ngắn nhất trong R U F, kèm cách
  chỉ dùng R U nếu có). Sinh lại: `./gradlew :domain:test --tests '*F2LCasesTest*' -Df2l.out=/tmp/f2l.txt`.

## Test

```bash
./gradlew :domain:test :data:testDebugUnitTest :app:testDebugUnitTest
```

Mọi quy tắc nghiệp vụ nằm ở `:domain` nên test chạy trên JVM, không cần emulator.

## Thêm một tính năng mới

1. `:domain`: model + interface repository (nếu cần dữ liệu) + use case.
2. `:data`: hiện thực repository.
3. `di/AppContainer`: tạo repository và use case.
4. `:app/presentation/feature/<tên>`: UiState, ViewModel (thêm vào `AppViewModelFactory`), Screen/Content.
