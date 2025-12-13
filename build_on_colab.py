# Custom Pixel Dungeon - Android Build Script for Google Colab
# Run this notebook in Google Colab to build the Android APK

# ============================================================
# STEP 1: Install Java JDK 17 and Android SDK
# ============================================================

# Install JDK 17
!apt-get update -qq
!apt-get install -y openjdk-17-jdk-headless > /dev/null 2>&1
!java -version

# Set JAVA_HOME
import os
os.environ['JAVA_HOME'] = '/usr/lib/jvm/java-17-openjdk-amd64'

# Install Android SDK Command Line Tools
!mkdir -p /content/android-sdk/cmdline-tools
%cd /content/android-sdk/cmdline-tools
!wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
!unzip -q commandlinetools-linux-11076708_latest.zip
!mv cmdline-tools latest

# Set Android SDK environment variables
os.environ['ANDROID_HOME'] = '/content/android-sdk'
os.environ['ANDROID_SDK_ROOT'] = '/content/android-sdk'
os.environ['PATH'] = f"{os.environ['PATH']}:/content/android-sdk/cmdline-tools/latest/bin:/content/android-sdk/platform-tools"

# Accept licenses and install required SDK components
!yes | sdkmanager --licenses > /dev/null 2>&1
!sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0" > /dev/null 2>&1

print("✅ JDK 17 and Android SDK installed successfully!")

# ============================================================
# STEP 2: Upload your project
# ============================================================
# Option A: Upload a ZIP file of your project
# from google.colab import files
# uploaded = files.upload()  # Upload your project zip
# !unzip -q your_project.zip -d /content/project

# Option B: Clone from GitHub (if project is on GitHub)
# !git clone https://github.com/yourusername/your-repo.git /content/project

# For now, let's create a placeholder - you'll need to upload your project
print("📁 Upload your project ZIP file using the files panel on the left")
print("   Or modify this cell to clone from GitHub")

# ============================================================
# STEP 3: Build the Android APK (run after uploading project)
# ============================================================

# Change to your project directory (adjust path as needed)
%cd /content/project

# Make gradlew executable
!chmod +x gradlew

# Build the release APK
!./gradlew android:assembleRelease --no-daemon

# ============================================================
# STEP 4: Download the APK
# ============================================================

from google.colab import files
import glob

# Find the built APK
apk_files = glob.glob('/content/project/android/build/outputs/apk/release/*.apk')
if apk_files:
    print(f"✅ APK built successfully: {apk_files[0]}")
    files.download(apk_files[0])
else:
    print("❌ APK not found. Check build output above for errors.")
    # Try debug APK
    debug_apks = glob.glob('/content/project/android/build/outputs/apk/debug/*.apk')
    if debug_apks:
        print(f"Found debug APK: {debug_apks[0]}")
        files.download(debug_apks[0])
