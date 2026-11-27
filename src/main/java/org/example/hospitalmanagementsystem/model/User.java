package org.example.hospitalmanagementsystem.model;

public class User {

        private final int userId;
        private final String username;
        private final String fullName;
        private final Role role;
        private final Integer doctorId;

        public User(int userId, String username, String fullName,
                    Role role, Integer doctorId) {
            this.userId = userId;
            this.username = username;
            this.fullName = fullName;
            this.role = role;
            this.doctorId = doctorId;
        }

        public int getUserId() {
            return userId;
        }

        public String getUsername() {
            return username;
        }

        public String getFullName() {
            return fullName;
        }

        public Role getRole() {
            return role;
        }

        public Integer getDoctorId() {
            return doctorId;
        }
}

