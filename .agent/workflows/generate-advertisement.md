---
description: Generate Custom Pixel Dungeon 2 advertisement video using Google AI Studio (Veo) and FFmpeg
---

# CPD2 Advertisement Video Generation Workflow

This workflow generates a 30-second advertisement video for Custom Pixel Dungeon 2 using Google AI Studio's Veo video generation (requires Google AI Pro subscription) and FFmpeg for assembly.

## Prerequisites

1. **Google AI Pro subscription** (for Veo access)
2. **FFmpeg installed** - Download from <https://ffmpeg.org/download.html>
   - Windows: `winget install ffmpeg` or download binary
3. **Output folder ready**: `C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips`

## Step 1: Create Output Directory

// turbo

```powershell
mkdir -Force "C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips"
```

## Step 2: Generate Video Clips in Google AI Studio

Open <https://aistudio.google.com> in your browser and sign in with your Google AI Pro account.

### Clip 1: Intro (save as `clip1_intro.mp4`)

Navigate to the video generation feature and enter this prompt:

```
Cinematic dark dungeon corridor, torch flames flickering on ancient stone walls, 
camera slowly pushing forward through mysterious shadows, golden particles and 
magical dust floating in shafts of light, epic fantasy atmosphere, dramatic 
lighting with purple and gold highlights, 4K quality, smooth camera movement, 
pixel art inspired but photorealistic textures
```

**Duration:** 6 seconds | **Aspect Ratio:** 16:9

### Clip 2: Modifier (save as `clip2_modifier.mp4`)

```
Magical transformation sequence in a dungeon, a heroic warrior in pixel art style 
being enhanced with glowing purple and gold magical runes swirling around them, 
equipment morphing and upgrading with spectacular light effects, power radiating 
outward, epic fantasy game trailer style, dramatic lighting, particles and 
magical energy bursting, 4K cinematic quality
```

**Duration:** 6 seconds | **Aspect Ratio:** 16:9

### Clip 3: Randomizer (save as `clip3_randomizer.mp4`)

```
Chaotic magical sequence showing multiple game items rapidly cycling and 
transforming, glowing dice rolling with electric blue energy, weapons and 
treasures shuffling in a whirlwind of randomization, question marks and symbols 
floating with lightning effects, vibrant electric blue and purple colors, 
exciting and energetic atmosphere, game trailer cinematics, 4K quality
```

**Duration:** 6 seconds | **Aspect Ratio:** 16:9

### Clip 4: Customizer (save as `clip4_customizer.mp4`)

```
Character customization showcase in magical fantasy setting, multiple hero 
silhouettes with different glowing equipment sets, UI elements floating around 
with warm orange and gold magical effects, sliders and options materializing, 
creative empowerment theme, paint brushes leaving magical trails, player taking 
control imagery, warm color palette, 4K cinematic game trailer style
```

**Duration:** 6 seconds | **Aspect Ratio:** 16:9

### Clip 5: Logo Reveal (save as `clip5_logo.mp4`)

```
Epic game logo reveal in dark dungeon throne room, golden ornate text emerging 
from darkness with rays of light spelling "CUSTOM PIXEL DUNGEON 2", treasure and 
legendary weapons surrounding, magical particles converging on text, premium 
fantasy game ending sequence, dramatic final shot, triumphant atmosphere, 4K 
cinematic quality
```

**Duration:** 6 seconds | **Aspect Ratio:** 16:9

**Save all clips to:** `C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips\`

## Step 3: Download Royalty-Free Epic Music

1. Go to <https://pixabay.com/music/search/epic%20cinematic/>
2. Download a 30-second epic orchestral track
3. Save as: `C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips\music.mp3`

## Step 4: Create File List for FFmpeg

// turbo

```powershell
@"
file 'clip1_intro.mp4'
file 'clip2_modifier.mp4'
file 'clip3_randomizer.mp4'
file 'clip4_customizer.mp4'
file 'clip5_logo.mp4'
"@ | Out-File -Encoding UTF8 "C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips\filelist.txt"
```

## Step 5: Concatenate Video Clips with FFmpeg

// turbo

```powershell
cd "C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips"
ffmpeg -f concat -safe 0 -i filelist.txt -c copy combined_video.mp4
```

## Step 6: Add Music Track

// turbo  

```powershell
cd "C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips"
ffmpeg -i combined_video.mp4 -i music.mp3 -c:v copy -c:a aac -shortest -map 0:v:0 -map 1:a:0 "CPD2_Advertisement_Final.mp4"
```

## Step 7: Add Text Overlays (Optional)

If you want to add text overlays like "MODIFY", "RANDOMIZE", etc., use this command:

```powershell
cd "C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips"
ffmpeg -i CPD2_Advertisement_Final.mp4 -vf "drawtext=text='MODIFY':fontcolor=gold:fontsize=72:x=(w-text_w)/2:y=(h-text_h)/2:enable='between(t,6,12)',drawtext=text='RANDOMIZE':fontcolor=cyan:fontsize=72:x=(w-text_w)/2:y=(h-text_h)/2:enable='between(t,12,18)',drawtext=text='CUSTOMIZE':fontcolor=orange:fontsize=72:x=(w-text_w)/2:y=(h-text_h)/2:enable='between(t,18,24)',drawtext=text='CUSTOM PIXEL DUNGEON 2':fontcolor=gold:fontsize=60:x=(w-text_w)/2:y=(h-text_h)/2-50:enable='between(t,24,30)',drawtext=text='Your Dungeon. Your Rules.':fontcolor=white:fontsize=36:x=(w-text_w)/2:y=(h-text_h)/2+30:enable='between(t,26,30)'" -c:a copy "CPD2_Advertisement_WithText.mp4"
```

## Final Output

Your completed advertisement video will be at:

```
C:\Users\gregh\.gemini\antigravity\brain\900d236f-96a5-46e9-ba97-1c3488268eec\video_clips\CPD2_Advertisement_Final.mp4
```

## Quick Reference - Narration Script

If you want to add voiceover later:

- 0:00-0:06: "In a dungeon where every run is different..."
- 0:06-0:12: "Modify the rules."
- 0:12-0:18: "Embrace the chaos."
- 0:18-0:24: "Craft your perfect adventure."
- 0:24-0:30: "Custom Pixel Dungeon 2. Your dungeon. Your rules."
