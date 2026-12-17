# FoldCover Switcher

Ứng dụng Android giúp **tắt màn hình trong và bật trực tiếp màn hình phụ ngoài khi đang mở máy gập** (hỗ trợ **vivo X Fold 5**, **Samsung Galaxy Z Fold 6 / 7**, Pixel Fold, OnePlus Open và các máy gập chạy Android 12–16).

## Tính năng chính

- **Tắt màn trong • Bật màn ngoài khi đang mở máy**: Sử dụng dịch vụ `cmd device_state` của Android thông qua **Shizuku (không cần Root)** hoặc **Root (`su`)**.
- **Tự động quét trạng thái phần cứng (`print-states`)**: Mỗi hãng (vivo OriginOS/FuntouchOS, Samsung One UI) đặt mã trạng thái khác nhau (`0: CLOSED/CLOSE`, `TENT`, `REAR_DISPLAY`, `COVER`...). App tự động đọc danh sách thực tế trên máy và cho phép chọn nhanh trạng thái phù hợp nhất.
- **Quick Settings Tile (Cài đặt nhanh)**: Kéo thanh thông báo xuống → chạm 1 lần vào ô **"Màn ngoài"** để tắt màn trong và dùng trực tiếp màn ngoài; chạm lại để khôi phục mặc định.
- **Shortcut 1 chạm & Tự động hóa**: Nhấn giữ biểu tượng ứng dụng để đưa nút **"Đổi màn hình"** ra màn hình chính, hoặc gọi `ToggleCoverActivity` từ Samsung Modes & Routines / phím cạnh / vivo Shortcut.
- **Thông báo an toàn (Khôi phục 1 chạm)**: Ghim nút **"Khôi phục mặc định"** trên thanh thông báo khi đang ép màn ngoài.
- **Rear Display Mode (Không cần Shizuku/Root)**: Tích hợp sẵn API chuẩn `androidx.window.area.WindowAreaController` để chuyển ứng dụng sang màn ngoài trên các máy hỗ trợ.

## Hướng dẫn cài đặt & sử dụng (Không cần Root)

1. **Build file APK**:
   - Mở thư mục dự án bằng **Android Studio** → `Build` → `Build Bundle(s) / APK(s)` → `Build APK(s)`.
   - Hoặc đẩy repo lên GitHub: workflow `.github/workflows/build-apk.yml` sẽ tự động build sẵn `FoldCoverSwitcher-debug-apk` để tải về cài trực tiếp lên điện thoại.
2. **Cài đặt Shizuku trên điện thoại gập**:
   - Tải **Shizuku** từ CH Play hoặc GitHub.
   - Bật *Tùy chọn nhà phát triển* → *Gỡ lỗi không dây (Wireless Debugging)* → ghép nối và bấm **Khởi chạy (Start)** trong Shizuku.
3. **Sử dụng FoldCover Switcher**:
   - Mở **FoldCover Switcher** → bấm **Cấp quyền Shizuku ngay**.
   - Chọn trạng thái đích (mặc định `0: CLOSED` / `CLOSE`; nếu trên máy của bạn `0` bị cảm biến bản lề ghi đè, hãy thử chọn `REAR_DISPLAY` hoặc `TENT`).
   - Bấm **Tắt màn trong • Bật màn ngoài**.
   - Khi muốn quay lại bình thường, bấm **Khôi phục mặc định** (hoặc gập/mở lại máy).

## Lưu ý kỹ thuật theo từng hãng

- **Samsung Galaxy Z Fold 6 / 7 (One UI)**: Thường hỗ trợ trạng thái `0 (CLOSE)`, `1 (TENT)`, `4 (REAR_DISPLAY)`. Nếu One UI tự tắt màn ngoài khi cảm biến bản lề thay đổi góc gập, hãy thử trạng thái `REAR_DISPLAY` hoặc `TENT` trong mục **Chọn trạng thái màn ngoài**.
- **vivo X Fold 5 (OriginOS / FuntouchOS)**: Hỗ trợ `cmd device_state state 0` (`CLOSED`) hoặc `REAR_DISPLAY` qua Shizuku. Đảm bảo đã tắt tối ưu pin cho Shizuku để kết nối luôn ổn định.
