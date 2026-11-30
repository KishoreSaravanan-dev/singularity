# Model Download Troubleshooting Guide

## Issue: Local Model Not Downloading

### Common Causes and Solutions:

#### 1. **Check Internet Connection**
- **Problem**: No internet or unstable connection
- **Solution**: 
  - Ensure you have a stable internet connection
  - The model is 350MB - requires good connection
  - Try switching to WiFi if on mobile data
  - Check if you can browse the web

#### 2. **Check Storage Space**
- **Problem**: Insufficient storage space
- **Solution**:
  - Need at least 450MB free space (350MB model + 100MB buffer)
  - Go to device Settings > Storage
  - Clear cache or delete unused apps
  - Check the debug info in Settings tab

#### 3. **Check Permissions**
- **Problem**: Missing INTERNET permission
- **Solution**:
  - Go to device Settings > Apps > Singularity > Permissions
  - Enable "Internet" permission if it exists
  - Reinstall app if permissions were denied

#### 4. **SDK Initialization Issues**
- **Problem**: RunAnywhere SDK not initializing properly
- **Solution**:
  - Check Logcat for errors (search "AIService")
  - Look for SDK initialization errors
  - Try Force Reset button in Settings

#### 5. **Download State Stuck**
- **Problem**: Download appears stuck at 0%
- **Solution**:
  - Wait 30-60 seconds (initial connection can be slow)
  - Click "Force Reset & Try Again" button
  - Kill and restart the app
  - Check device logs

#### 6. **Model URL Issues**
- **Problem**: Cannot reach HuggingFace servers
- **Solution**:
  - Check if HuggingFace is accessible in your region
  - Try accessing: https://huggingface.co/Qwen/Qwen1.5-0.5B-Chat-GGUF
  - May need VPN if region-blocked

### How to Debug:

#### Step 1: Check Debug Info
1. Open app
2. Go to Settings tab
3. Scroll to "Debug Information"
4. Check the output for:
   - SDK Initialized: should be "true"
   - Available Storage: should be >450MB
   - State: check current state
   - SDK Version: should show version number

#### Step 2: Check Logs in Android Studio
1. Open Logcat in Android Studio
2. Filter by "AIService"
3. Look for errors with tag "AIService"
4. Common errors to look for:
   ```
   "Failed to initialize SDK"
   "Insufficient storage"
   "Download error"
   "Network error"
   ```

#### Step 3: Try Force Reset
1. Go to Settings tab
2. If there's an error, you'll see "Force Reset & Try Again" button
3. Click it to clear all state
4. Try downloading again

#### Step 4: Monitor Download Progress
- Progress should update from 0% to 100%
- Download takes 2-5 minutes depending on connection
- Watch for state changes in the UI:
  - "Checking device compatibility..."
  - "Preparing environment..."
  - "Registering model..."
  - "Starting download..."
  - "Downloading: X%"
  - "Download complete, verifying..."
  - "Loading LLM model..."
  - "All models ready!"

### Expected Logcat Output (Success):

```
D/AIService: ===== Starting Model Setup =====
D/AIService: Step 1: Checking device compatibility
D/AIService: Device compatibility: OK
D/AIService: Step 2: Initializing SDK
D/AIService: SDK initialized successfully
D/AIService: SDK Version: [version]
D/AIService: Step 3: Registering LLM model
D/AIService: Model registered with ID: [id]
D/AIService: Step 4: Starting model download for ID: [id]
D/AIService: Download progress: 0%
D/AIService: Download progress: 5%
D/AIService: Download progress: 10%
...
D/AIService: Download progress: 100%
D/AIService: Download completed successfully
D/AIService: Step 5: Download successful, proceeding to load model
D/AIService: LLM model loaded successfully
D/AIService: AIService fully initialized and ready
```

### Error Messages Explained:

| Error | Cause | Solution |
|-------|-------|----------|
| "Insufficient storage" | Less than 450MB free | Clear space on device |
| "Failed to initialize SDK" | SDK initialization error | Restart app, check logs |
| "Download failed: Unknown error" | Network or server issue | Check internet, try again |
| "Model not ready" | Download incomplete | Re-download from Settings |
| "Download did not complete properly" | Connection interrupted | Restart download |

### Testing Checklist:

- [ ] Internet connection is active and stable
- [ ] Device has >450MB free storage
- [ ] INTERNET permission is granted
- [ ] Not using VPN (unless required for region)
- [ ] WiFi preferred over mobile data
- [ ] No firewall blocking the download
- [ ] Device is not in battery saver mode
- [ ] Debug info shows SDK is initialized

### Alternative Solutions:

#### Option 1: Use Demo Screen for Testing
- The RunAnywhereDemoScreen has a setup tab
- Try downloading from there to isolate the issue

#### Option 2: Check RunAnywhere SDK Status
- Visit: https://runanywhere.ai/docs
- Check for known issues or updates

#### Option 3: Manual Verification
1. After attempting download, check files directory
2. Look for model files in: `/data/data/com.example.singularity/files/`
3. Model file should be ~350MB

### Need More Help?

1. **Collect Logs**:
   - Run: `adb logcat -s AIService:* *:E`
   - Save output to file
   - Share with developer

2. **Debug Info**:
   - Copy debug info from Settings tab
   - Include in bug report

3. **Environment Details**:
   - Android version
   - Device model
   - Available RAM
   - Network type (WiFi/4G/5G)

---

## Quick Fix Commands (Android Studio):

```bash
# Clear app data and reinstall
adb uninstall com.example.singularity
adb install app/build/outputs/apk/debug/app-debug.apk

# Check available storage
adb shell df -h

# Monitor logs live
adb logcat -s AIService:D

# Check if model file exists
adb shell ls -lh /data/data/com.example.singularity/files/
```

---

**Remember**: The model is 350MB and takes 2-5 minutes to download on good connection. Be patient and watch the progress!
