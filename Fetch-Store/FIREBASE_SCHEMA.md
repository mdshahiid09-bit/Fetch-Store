# Fetch Store — Firebase Spark RTDB Schema (for Separate Admin Panel)

- **Project ID:** `fetch-store-pro`
- **Database URL:** `https://fetch-store-pro-default-rtdb.firebaseio.com`
- **Admin UID:** `MBsD5y10VAaJBINX4DPrMqmhJwy2`
- **Admin Email:** `officialshahid156@gmail.com`

## RTDB Tree Structure
```json
{
  "config": {
    "maintenance": {
      "enabled": false,
      "title": "Store Under Maintenance",
      "message": "We are upgrading Fetch Store servers. Please check back shortly.",
      "eta": "Back in ~15 mins"
    },
    "forceUpdate": {
      "enabled": false,
      "minVersion": "3.0.0",
      "apkUrl": "",
      "changelog": ""
    },
    "announcement": {
      "enabled": false,
      "title": "Welcome to Fetch Store v3.0",
      "message": "Submit your open-source Android app directly from the + button!",
      "actionUrl": ""
    },
    "allowSubmissions": true
  },
  "apps": {
    "my-app-id": {
      "id": "my-app-id",
      "name": "My App",
      "packageName": "com.example.myapp",
      "developer": "Shahid",
      "category": "Utilities",
      "tagline": "One-line tagline",
      "description": "Full app description",
      "iconUrl": "https://...",
      "screenshots": ["https://..."],
      "githubRepo": "owner/repo",
      "apkAssetMatch": ".apk",
      "directApkUrl": "",
      "versionName": "1.0.0",
      "versionCode": 1,
      "changelog": "- Initial release",
      "tags": ["foss", "android"],
      "featured": true,
      "enabled": true
    }
  },
  "repositories": {
    "repo-1": {
      "name": "Official Catalog",
      "url": "https://raw.githubusercontent.com/mdshahiid09-bit/Fetch-Store/main/catalog/catalog.json",
      "enabled": true
    }
  },
  "submissions": {
    "<pushId>": {
      "appName": "...",
      "packageName": "...",
      "developer": "...",
      "githubRepo": "owner/repo",
      "category": "Utilities",
      "tagline": "...",
      "description": "...",
      "iconUrl": "...",
      "screenshots": [],
      "apkAssetMatch": ".apk",
      "contactEmail": "...",
      "status": "pending", // "pending" | "approved" | "rejected"
      "adminReason": "",   // Optional approval note or rejection reason from Admin Panel
      "reviewedAt": 0,
      "submittedAt": 1732800000000
    }
  }
}
```
