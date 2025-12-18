package com.windnsoft.smartwalkietalkie;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.CoreMatchers.containsString;

import android.Manifest;
import android.content.Context;
import android.content.Intent;

import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.rule.GrantPermissionRule;

import com.windnsoft.smartwalkietalkie.service.TalkieService;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TalkieFragmentTest {
    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);
    @Rule
    public GrantPermissionRule permissionRule = GrantPermissionRule.grant(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_PHONE_NUMBERS, // 안드로이드 버전에 따라 필요
            // 무전기 앱이므로 아래 권한들도 미리 허용해두는 것이 좋습니다.
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
    );
    @Test
    public void broadcastIntentInTalkiFragment() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();

        // 1. 가짜 Intent 발송
        Intent intent = new Intent(TalkieService.ACTION_STATE);
        intent.putExtra(TalkieService.EXTRA_STATE, "HEARING");
        intent.putExtra(TalkieService.EXTRA_TALKER_NAME, "홍길동");

        // 브로드캐스트 전송
        LocalBroadcastManager.getInstance(context).sendBroadcast(intent);

        // 2. UI 검증 (Espresso)
        onView(withId(R.id.tkTalkerTxt)).check(matches(withText(containsString("홍길동"))));

    }
}
