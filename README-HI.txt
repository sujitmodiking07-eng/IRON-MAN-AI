IRON MAN AI - JARVIS + ULTRON (Android starter project)
=======================================================

यह पहला चलने योग्य starter संस्करण है:
- Android ऐप में JARVIS और ULTRON mode switch
- ऐप खुला रहने पर START LISTENING से हिंदी voice recognition
- "Hey Jarvis" / "Hey Ultron" बोलने पर mode switch
- Text-to-Speech से जवाब
- समय और कुछ basic commands

महत्वपूर्ण सीमाएँ:
1. यह अभी हमेशा background में सुनने वाला wake-word engine नहीं है।
2. Android SpeechRecognizer फोन के speech recognition provider पर निर्भर है; इंटरनेट लग सकता है।
3. स्क्रीन बंद/ऐप background होने पर listening बंद हो सकती है।
4. असली offline always-on wake word के लिए अलग trained keyword model और foreground microphone service चाहिए।
5. अभी Gemini/किसी cloud AI API की key शामिल नहीं है। API key को APK में hardcode न करें।

TERMUX में build:
1. ZIP को Download में extract करें।
2. Termux में:
   pkg update -y
   pkg install openjdk-17 gradle unzip -y
   termux-setup-storage
3. Project folder में जाएँ:
   cd ~/storage/downloads/IRON-MAN-AI
   gradle --version
   gradle --no-daemon assembleDebug
4. APK यहाँ बनेगा:
   app/build/outputs/apk/debug/app-debug.apk

अगर Android SDK नहीं मिलता:
- Termux में Android SDK setup करना अलग चरण है। सबसे आसान भरोसेमंद build तरीका GitHub Actions या Android Studio वाला Linux/PC है।
- सिर्फ Gradle install करने से Android SDK अपने-आप install नहीं होता।

फोन में install:
APK को खोलें, Install करें, Microphone permission Allow करें।
ऐप खोलकर START LISTENING दबाएँ और "Hey Jarvis" या "Hey Ultron" बोलें।
