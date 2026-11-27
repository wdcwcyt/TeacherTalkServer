package com.zl.teacherttalk.service;

import com.aliyun.dypnsapi20170525.Client;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.CheckSmsVerifyCodeResponse;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.tea.TeaException;
import com.aliyun.teaopenapi.models.Config;
import com.zl.teacherttalk.config.AliyunSmsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AliyunSmsService {

    private static final Logger log = LoggerFactory.getLogger(AliyunSmsService.class);
    private static final String COUNTRY_CODE = "86";
    private static final String SENSITIVE_VALUE_NOT_LOGGED = "[not logged]";

    private final AliyunSmsProperties properties;
    private final Client client;

    public AliyunSmsService(AliyunSmsProperties properties) {
        this.properties = properties;
        requireConfigured(properties.accessKeyId(), "ALIYUN_ACCESS_KEY_ID");
        requireConfigured(properties.accessKeySecret(), "ALIYUN_ACCESS_KEY_SECRET");
        requireConfigured(properties.signName(), "ALIYUN_SMS_SIGN_NAME");
        requireConfigured(properties.templateCode(), "ALIYUN_SMS_TEMPLATE_CODE");
        requireConfigured(properties.templateParam(), "ALIYUN_SMS_TEMPLATE_PARAM");

        Config config = new Config()
                .setAccessKeyId(properties.accessKeyId())
                .setAccessKeySecret(properties.accessKeySecret())
                .setEndpoint(properties.endpoint())
                .setRegionId(properties.regionId());
        try {
            this.client = new Client(config);
        } catch (Exception exception) {
            throw new IllegalStateException("阿里云短信客户端初始化失败", exception);
        }
    }

    public void sendCode(String phone) {
        SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                .setCountryCode(COUNTRY_CODE)
                .setPhoneNumber(phone)
                .setSignName(properties.signName())
                .setTemplateCode(properties.templateCode())
                .setTemplateParam(properties.templateParam())
                .setCodeLength(properties.codeLength())
                .setCodeType(properties.codeType())
                .setValidTime(properties.validTimeSeconds())
                .setDuplicatePolicy(properties.duplicatePolicy())
                .setInterval(properties.resendIntervalSeconds())
                .setReturnVerifyCode(false);

        if (properties.schemeName() != null && !properties.schemeName().isBlank()) {
            request.setSchemeName(properties.schemeName());
        }

        try {
            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCode(request);
            requireProviderSuccess(response);
            String requestId = response.getBody().getModel() == null
                    ? null
                    : response.getBody().getModel().getRequestId();
            log.info("短信验证码发送请求成功: phone={}, requestId={}", maskPhone(phone), requestId);
        } catch (TeaException exception) {
            logTeaException(phone, exception);
            throw new IllegalStateException("短信服务暂时不可用", exception);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("短信服务暂时不可用", exception);
        }
    }

    public boolean verifyCode(String phone, String code) {
        CheckSmsVerifyCodeRequest request = new CheckSmsVerifyCodeRequest()
                .setCountryCode(COUNTRY_CODE)
                .setPhoneNumber(phone)
                .setVerifyCode(code);

        if (properties.schemeName() != null && !properties.schemeName().isBlank()) {
            request.setSchemeName(properties.schemeName());
        }

        try {
            CheckSmsVerifyCodeResponse response = client.checkSmsVerifyCode(request);
            requireProviderSuccess(response, phone);
            String verifyResult = response.getBody().getModel() == null
                    ? null
                    : response.getBody().getModel().getVerifyResult();
            if (!"PASS".equals(verifyResult)) {
                logCheckFailure(phone, response);
                return false;
            }
            return true;
        } catch (TeaException exception) {
            return handleVerifyException(phone, exception);
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("短信服务暂时不可用", exception);
        }
    }

    private void requireProviderSuccess(SendSmsVerifyCodeResponse response) {
        if (response == null
                || response.getBody() == null
                || !Boolean.TRUE.equals(response.getBody().getSuccess())
                || !"OK".equals(response.getBody().getCode())) {
            logSendFailure(response);
            throw new IllegalStateException("阿里云短信发送接口返回失败");
        }
    }

    private void requireProviderSuccess(CheckSmsVerifyCodeResponse response, String phone) {
        if (response == null
                || response.getBody() == null
                || !Boolean.TRUE.equals(response.getBody().getSuccess())
                || !"OK".equals(response.getBody().getCode())) {
            logCheckFailure(phone, response);
            throw new IllegalStateException("阿里云验证码核验接口返回失败");
        }
    }

    private void logSendFailure(SendSmsVerifyCodeResponse response) {
        if (response == null) {
            log.warn("阿里云短信发送失败: response=null");
            return;
        }
        if (response.getBody() == null) {
            log.warn(
                    "阿里云短信发送失败: statusCode={}, headers={}, body=null",
                    response.getStatusCode(),
                    response.getHeaders()
            );
            return;
        }

        var body = response.getBody();
        var model = body.getModel();
        log.warn(
                "阿里云短信发送失败: statusCode={}, headers={}, success={}, code={}, "
                        + "message={}, accessDeniedDetail={}, bizId={}, outId={}, "
                        + "requestId={}, verifyCode={}",
                response.getStatusCode(),
                response.getHeaders(),
                body.getSuccess(),
                body.getCode(),
                body.getMessage(),
                body.getAccessDeniedDetail(),
                model == null ? null : model.getBizId(),
                model == null ? null : model.getOutId(),
                model == null ? null : model.getRequestId(),
                SENSITIVE_VALUE_NOT_LOGGED
        );
    }

    private void logCheckFailure(String phone, CheckSmsVerifyCodeResponse response) {
        String maskedPhone = phone == null ? null : maskPhone(phone);
        if (response == null) {
            log.warn("阿里云验证码核验失败: phone={}, response=null", maskedPhone);
            return;
        }
        if (response.getBody() == null) {
            log.warn(
                    "阿里云验证码核验失败: phone={}, statusCode={}, headers={}, body=null",
                    maskedPhone,
                    response.getStatusCode(),
                    response.getHeaders()
            );
            return;
        }

        var body = response.getBody();
        var model = body.getModel();
        log.warn(
                "阿里云验证码核验失败: phone={}, statusCode={}, headers={}, success={}, "
                        + "code={}, message={}, accessDeniedDetail={}, outId={}, verifyResult={}",
                maskedPhone,
                response.getStatusCode(),
                response.getHeaders(),
                body.getSuccess(),
                body.getCode(),
                body.getMessage(),
                body.getAccessDeniedDetail(),
                model == null ? null : model.getOutId(),
                model == null ? null : model.getVerifyResult()
        );
    }

    private static void requireConfigured(String value, String variableName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(variableName + " 未配置");
        }
    }

    private boolean handleVerifyException(String phone, TeaException exception) {
        if ("400".equals(exception.getCode())
                && exception.getMessage() != null
                && exception.getMessage().contains("验证失败")) {
            log.warn("验证码核验未通过: phone={}", maskPhone(phone));
            return false;
        }
        logTeaException(phone, exception);
        throw new IllegalStateException("短信服务暂时不可用", exception);
    }

    private void logTeaException(String phone, TeaException exception) {
        log.warn(
                "阿里云短信异常: phone={}, code={}, statusCode={}, message={}, "
                        + "description={}, data={}, accessDeniedDetail={}",
                maskPhone(phone),
                exception.getCode(),
                exception.getStatusCode(),
                exception.getMessage(),
                exception.getDescription(),
                exception.getData(),
                exception.getAccessDeniedDetail()
        );
    }

    private static String maskPhone(String phone) {
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
}
