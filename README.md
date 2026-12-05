# Bóng Đá TV v3 - Đã sửa triệt để lỗi Build APK trên GitHub Actions (Android 7.0+)

Bản **v3.0** giữ nguyên toàn bộ giao diện thẻ trận đấu giống web gốc và khắc phục 3 lỗi làm dừng GitHub Actions ở bản trước:
1. Đồng bộ phiên bản `Media3 ExoPlayer 1.3.1` & `AndroidX Core 1.12.0` khớp `compileSdk 34` (tránh lỗi lệch `minCompileSdk 35` ở bước `checkDebugAarMetadata`).
2. Bổ sung `@OptIn(UnstableApi::class)` cấp lớp cho `PlayerActivity` (khắc phục lỗi biên dịch `controllerAutoShow = false`).
3. Nâng cấp `.github/workflows/build-apk.yml` tự động chấp nhận giấy phép Android SDK và **tự động giải nén nếu bạn tải thẳng file `.zip` lên GitHub**.
