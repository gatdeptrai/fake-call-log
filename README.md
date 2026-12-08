# Fake Call Log (Android)

App tạo log cuộc gọi giả trong nhật ký cuộc gọi của máy, **tự động điền số cuối cùng** trong lịch sử.

## Tính năng
- Mở app → tự lấy số của cuộc gọi gần nhất (mặc định: cuộc gọi **đi** gần nhất; bỏ tick để lấy bất kỳ loại nào).
- Chọn loại: Gọi đi / Gọi đến / Gọi nhỡ.
- Đặt thời lượng (giây) và ngày giờ (mặc định là bây giờ).
- Tạo nhiều log một lần (1–100), mỗi log lùi thời gian để không trùng.

## Cấu trúc
```
settings.gradle.kts, build.gradle.kts, gradle.properties
app/build.gradle.kts
app/src/main/AndroidManifest.xml          – quyền READ/WRITE_CALL_LOG
app/src/main/res/layout/activity_main.xml – giao diện
app/src/main/java/.../MainActivity.kt     – logic đọc số cuối + ghi log
```

## Tải APK (không cần Android Studio)
Mở link này trên điện thoại để tải bản mới nhất rồi cài (cài đè lên bản cũ được, không cần gỡ):

**https://github.com/gatdeptrai/fake-call-log/releases/latest/download/fake-call-log.apk**

Mỗi lần đưa code lên GitHub, tab **Actions** tự build bản mới (2–3 phút) và đăng lên trang **Releases**.

## Cách chạy bằng Android Studio
1. Mở thư mục này bằng **Android Studio** (bản Ladybug trở lên), để nó tự tạo Gradle wrapper và sync.
2. Cắm điện thoại Android (bật USB debugging) → bấm **Run**.
3. Lần đầu mở app, cho phép quyền **Nhật ký cuộc gọi**.

## Lưu ý
- **Chỉ chạy được trên Android.** iOS không cho app bên thứ ba đọc hay ghi lịch sử cuộc gọi.
- Google Play chỉ cho app trình quay số mặc định dùng quyền call log, nên app này cài bằng APK (sideload), không đưa lên Play được.
- Một số máy (Xiaomi/MIUI, Oppo/ColorOS…) cần bật thêm quyền trong *Cài đặt → Ứng dụng → Quyền khác*.
- Log tạo ra chỉ tồn tại trên máy, không có trong dữ liệu nhà mạng.
