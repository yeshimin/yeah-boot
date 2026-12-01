package com.yeshimin.yeahboot.app.auth;

import com.yeshimin.yeahboot.auth.service.TerminalAndTokenControlService;
import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.common.enums.AuthTerminalEnum;
import com.yeshimin.yeahboot.common.common.enums.SysConfigEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.domain.entity.AppUserEntity;
import com.yeshimin.yeahboot.data.repository.AppUserRepo;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.mq.MqMessage;
import com.yeshimin.yeahboot.mq.MqPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppAuthServiceTest {

    @Mock
    private AppUserRepo appUserRepo;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TerminalAndTokenControlService controlService;
    @Mock
    private DynamicConfigService dynamicConfigService;
    @Mock
    private CacheService cacheService;
    @Mock
    private IdService idService;
    @Mock
    private MqPublisher mqPublisher;
    @InjectMocks
    private AppAuthService service;

    @Test
    void sendSmsCodeSkipsRealSmsWhenTestModeEnabled() {
        when(dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_LENGTH)).thenReturn(6);
        when(dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_EXP_SECONDS)).thenReturn(300);
        when(dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED)).thenReturn(true);

        service.sendSmsCode(smsDto("13800000000"));

        verify(cacheService).set(anyString(), anyString(), eq(300L));
        verifyNoInteractions(mqPublisher);
    }

    @Test
    void sendSmsCodeSendsRealSmsWhenTestModeDisabled() {
        when(dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_LENGTH)).thenReturn(6);
        when(dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_EXP_SECONDS)).thenReturn(300);
        when(dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED)).thenReturn(false);

        service.sendSmsCode(smsDto("13800000000"));

        verify(cacheService).set(anyString(), anyString(), eq(300L));
        verify(mqPublisher).publish(any(MqMessage.class));
    }

    @Test
    void loginAcceptsConfiguredTestCodeWithoutCachedSmsCode() {
        AppUserEntity user = new AppUserEntity();
        user.setId(1L);
        when(appUserRepo.findOneByMobile("13800000000")).thenReturn(user);
        when(dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED)).thenReturn(true);
        when(dynamicConfigService.getString(SysConfigEnum.APP_SMS_TEST_CODE_VALUE)).thenReturn("123456");
        when(controlService.doControl("1", AuthSubjectEnum.APP.getValue(),
                AuthTerminalEnum.APP.getValue())).thenReturn("test-token");

        LoginVo result = service.login(loginDto("123456"));

        assertEquals("test-token", result.getToken());
        verify(cacheService, never()).get(anyString());
        verifyNoInteractions(passwordService);
    }

    @Test
    void loginUsesConfigDefaultTestCodeWhenConfiguredValueBlank() {
        AppUserEntity user = new AppUserEntity();
        user.setId(1L);
        when(appUserRepo.findOneByMobile("13800000000")).thenReturn(user);
        when(dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED)).thenReturn(true);
        when(dynamicConfigService.getString(SysConfigEnum.APP_SMS_TEST_CODE_VALUE)).thenReturn("");
        when(controlService.doControl("1", AuthSubjectEnum.APP.getValue(),
                AuthTerminalEnum.APP.getValue())).thenReturn("test-token");

        LoginVo result = service.login(loginDto("999999"));

        assertEquals("test-token", result.getToken());
        verify(cacheService, never()).get(anyString());
    }

    @Test
    void loginRejectsTestCodeWhenTestModeDisabled() {
        AppUserEntity user = new AppUserEntity();
        user.setId(1L);
        when(appUserRepo.findOneByMobile("13800000000")).thenReturn(user);
        when(dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED)).thenReturn(false);
        when(cacheService.get(anyString())).thenReturn(null);

        BaseException exception = assertThrows(BaseException.class,
                () -> service.login(loginDto("999999")));

        assertEquals("短信验证码不匹配", exception.getMessage());
        verifyNoInteractions(controlService, passwordService);
    }

    private SendSmsCodeDto smsDto(String mobile) {
        SendSmsCodeDto dto = new SendSmsCodeDto();
        dto.setMobile(mobile);
        return dto;
    }

    private LoginDto loginDto(String smsCode) {
        LoginDto dto = new LoginDto();
        dto.setMobile("13800000000");
        dto.setSmsCode(smsCode);
        return dto;
    }
}
