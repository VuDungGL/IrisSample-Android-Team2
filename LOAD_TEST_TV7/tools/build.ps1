param([string]$slot='st')
$env:ANDROID_HOME="C:\Users\thanh\AppData\Local\Android\Sdk"
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat --offline -I LOAD_TEST_TV7/tools/load.gradle "-PloadSlot=$slot" -PinstrumentationBuildType=qa assembleQa assembleQaAndroidTest --console=plain
exit $LASTEXITCODE
