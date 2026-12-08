.PHONY: build install grant-usage set-default restore-default

APK := dist/minimal-tv-launcher.apk

build:
	mkdir -p dist
	DOCKER_BUILDKIT=1 docker build --file Dockerfile.build --target export --output type=local,dest=dist .

install:
	adb install -r $(APK)
	adb shell cmd package compile -m speed -f com.minimaltv.launcher

grant-usage:
	adb shell appops set com.minimaltv.launcher android:get_usage_stats allow

# Replace stock Google TV / Android TV launcher (fully reversible with restore-default)
set-default:
	adb shell cmd role add-role-holder --user 0 android.app.role.HOME com.minimaltv.launcher || true
	adb shell cmd package set-home-activity com.minimaltv.launcher/.MainActivity

restore-default:
	adb shell pm enable com.google.android.tungsten.setupwraith || true
	adb shell pm enable com.google.android.apps.tv.launcherx || true
	adb shell cmd role add-role-holder --user 0 android.app.role.HOME com.google.android.apps.tv.launcherx || true
	adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity || \
	adb shell cmd package set-home-activity com.google.android.tvlauncher/.MainActivity
