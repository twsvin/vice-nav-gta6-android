# VICE NAV VI — GTA 6 Style Google Maps GPS Navigation App (Android)

以 **Google Maps Android SDK + Jetpack Compose** 為基底，完整還原 **GTA 6 (Vice City / Leonida)** 地圖 UI、9-Tab Index 索引、專屬圖標系統及 3D 霓虹粉紅 GPS 導航體驗。

## 快速設定 Google Maps API Key

1. 打開專案根目錄嘅 `local.properties`：
   ```properties
   sdk.dir=/Users/sang/Library/Android/sdk
   MAPS_API_KEY=填入你嘅_GOOGLE_MAPS_API_KEY
   ```
2. 確保你嘅 Google Cloud Project 已啟用以下 4 個新版 API：
   - **Maps SDK for Android**（地圖底圖與 3D 建築）
   - **Routes API**（`routes.googleapis.com/directions/v2:computeRoutes` 即時交通 GPS 轉彎路線與高清 Polyline）
   - **Places API (New)**（`places.googleapis.com/v1` 新版 Autocomplete、Place Details 及單次多分類 Nearby Search）
   - **Geocoding API**（自動顯示目前地區名稱）
3. 執行 Build 或於 Android Studio 執行：
   ```bash
   JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./gradlew assembleDebug
   ```

## 主要功能

- **GTA 6 專屬地圖底圖**：內置 `TACTICAL`（霧面深灰戰術雷達）、`VICE DUSK`（Vice City 日落暗紫）及 `SATELLITE`（衛星混合）三種 Google Maps 樣式，隱藏原生雜亂 POI，只顯示 GTA 6 風格標記。
- **100% 訂製 GTA 6 Vector 圖標系統**：
  - 粉紅底黑字主線標記、黑底粉紅邊支線標記、紫色隨機任務＋紫色探索圓圈
  - 具象場地標記（Ammu-Nation 手槍、Mod Shop 車輪齒輪、剪髮廳剪刀、服裝店、油站、安全屋、夜店、餐廳、醫院、警署、收藏品）
  - 橙色菱形「新發現」標記 & 沙漏「限時」標記
  - 縮放防雜亂 **Micro-Blips**（拉遠自動縮小成微點）
  - 白色黑邊方向箭嘴 Player Cursor + 雷達視野扇形
- **GTA 6 Pause Map 9-Tab Index 側欄**：9 大分類一鍵篩選並自動計算實時距離。
- **GTA 6 3D 傾斜 GPS 導航 HUD**：
  - 雙層發光霓虹粉紅路線（已行駛路段自動變暗）
  - 頂部 iFruit GPS 轉彎提示 + **霓虹粉紅車道指引 (Lane Guidance)**
  - 底部圓角霧面深灰遙測 HUD（時速、剩餘距離、ETA、方位角及經典三段式狀態條）
  - **廣東話 / 英文語音導航**、**On-Foot 隱身頂部羅盤模式**、**Pursuit 紅藍閃燈特效** 及 **室內模擬駕駛 (SIM DRIVE)** 測試模式。
