package com.zhipeiyi.medical.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public static class RegisterRequest {
        @NotBlank(message = "用户名不能为空")
        @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "用户名需为3-20位字母、数字或下划线")
        private String username;

        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^\\d{6,20}$", message = "登录密码需为至少6位纯数字（6-20位）")
        private String password;

        private String realName;
        private String phone;
        private String gender;
        private Integer age;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getRealName() { return realName; }
        public void setRealName(String realName) { this.realName = realName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
    }

    public static class UpdateProfileRequest {
        @NotBlank(message = "患者姓名不能为空")
        @Size(max = 64, message = "姓名长度不能超过64位")
        private String realName;

        @NotBlank(message = "联系电话不能为空")
        @Size(max = 32, message = "联系电话格式不正确")
        private String phone;

        @NotBlank(message = "请选择性别")
        private String gender;

        @NotNull(message = "请填写年龄")
        @Min(value = 1, message = "年龄需大于0")
        @Max(value = 120, message = "年龄需小于等于120")
        private Integer age;

        public String getRealName() { return realName; }
        public void setRealName(String realName) { this.realName = realName; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
    }

    public static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;

        @NotBlank(message = "密码不能为空")
        private String password;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }

    public static class UserProfile {
        private Long id;
        private String username;
        private String realName;
        private String phone;
        private String gender;
        private Integer age;
        private boolean profileCompleted;

        public UserProfile(Long id, String username, String realName, String phone, String gender, Integer age, boolean profileCompleted) {
            this.id = id;
            this.username = username;
            this.realName = realName;
            this.phone = phone;
            this.gender = gender;
            this.age = age;
            this.profileCompleted = profileCompleted;
        }

        public Long getId() { return id; }
        public String getUsername() { return username; }
        public String getRealName() { return realName; }
        public String getPhone() { return phone; }
        public String getGender() { return gender; }
        public Integer getAge() { return age; }
        public boolean isProfileCompleted() { return profileCompleted; }
    }

    public static class AuthResult {
        private String token;
        private UserProfile user;

        public AuthResult(String token, UserProfile user) {
            this.token = token;
            this.user = user;
        }

        public String getToken() { return token; }
        public UserProfile getUser() { return user; }
    }
}
