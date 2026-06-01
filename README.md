# DealSnap 📍📸

**DealSnap** is a modern Android application designed to bridge the gap between local sellers and bargain hunters. Using real-time location-based services, DealSnap allows users to discover, share, and manage the best deals around them on an interactive map.

---

## 🚀 Features

### 🛒 For Buyers
- **Interactive Map:** Discover deals in real-time on a Google Map.
- **Category Filters:** Easily filter deals by categories like **Food**, **Electronics**, and **Fashion**.
- **Real-time Search:** Search for specific deals by title instantly.
- **Global Broadcasts:** Get notified immediately when a new deal is posted anywhere.
- **Nearby Notifications:** Receive system notifications when a great deal is posted within 10km of your location.
- **Favorites:** Save your favorite deals to a dedicated "Saved" list for quick access.
- **User Profile:** Manage your personal information and profile picture.

### 🏪 For Sellers
- **Easy Posting:** Post a deal with a photo, price, category, and precise map location.
- **Seller Dashboard:** Manage all your active deals in one place.
- **Edit & Delete:** Update your deal's title or price, or remove it entirely when it's sold out.
- **Image Hosting:** High-quality image uploads powered by Cloudinary.

---

## 🛠 Tech Stack

- **Language:** Kotlin
- **Architecture:** MVVM (Model-View-ViewModel) approach with ViewBinding.
- **Backend:** 
    - **Firebase Authentication:** Secure user sign-up and login.
    - **Firebase Firestore:** Real-time NoSQL database for deals and user data.
- **Maps & Location:** 
    - **Google Maps SDK:** Interactive map interface.
    - **Fused Location Provider:** Accurate user positioning.
- **Media:** 
    - **Cloudinary:** Cloud-based image management and hosting.
    - **Glide:** Efficient image loading and caching.
- **UI/UX:** Material Design Components for a sleek, modern look.

---

## 📸 Screenshots
*(Add your screenshots here later)*

---

## ⚙️ Installation & Setup

1.  **Clone the repository:**
    ```bash
    git clone https://github.com/YOUR_USERNAME/DealSnap.git
    ```
2.  **Firebase Setup:**
    - Create a project on the [Firebase Console](https://console.firebase.google.com/).
    - Add an Android app and download the `google-services.json` file.
    - Place `google-services.json` in the `app/` directory of the project.
    - Enable **Email/Password Authentication** and **Cloud Firestore**.
3.  **API Keys:**
    - Get a Google Maps API Key from [Google Cloud Console](https://console.cloud.google.com/).
    - Add the key to your `AndroidManifest.xml` or `local.properties`.
4.  **Cloudinary Setup:**
    - Update your Cloudinary credentials in `PostDealActivity.kt`.
5.  **Build and Run:**
    - Open the project in Android Studio and hit **Run**.

---

## 🤝 Contributing
Contributions, issues, and feature requests are welcome!

---

## 📜 License
This project is [MIT](https://opensource.org/licenses/MIT) licensed.

---
*Developed with ❤️ by Hasan Raza*
