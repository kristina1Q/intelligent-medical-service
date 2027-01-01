package com.zhipeiyi.medical.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {
    public static class RegisterRequest {
        @NotBlank(message = "用户名不能为空")
        @Size(min = 3, max = 32, message = "用户名长度需为3-32位")
        private String username;

        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 64, message = "密码至少6位")
        private String password;

        @NotBlank(message = "姓名不能为空")
        private String realName;

        private String phone;
        private String gender = "未知";
        private Integer age = 25;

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

        public UserProfile(Long id, String username, String realName, String phone, String gender, Integer age) {
            this.id = id;
            this.username = username;
            this.realName = realName;
            this.phone = phone;
            this.gender = gender;
            this.age = age;
        }

        public Long getId() { return id; }
        public String getUsername() { return username; }
        public String getRealName() { return realName; }
        public String getPhone() { return phone; }
        public String getGender() { return gender; }
        public Integer getAge() { return age; }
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
