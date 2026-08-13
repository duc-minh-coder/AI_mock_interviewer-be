package com.example.AI_mock_interviewer.enums;

import lombok.Getter;

@Getter
public enum OTPTypeEnum {
    VERIFY_ACCOUNT,
    RESET_PASSWORD,
    LOGIN_2FA,
    CHANGE_EMAIL,
    CUSTOM // nếu cần các loại khác
}
