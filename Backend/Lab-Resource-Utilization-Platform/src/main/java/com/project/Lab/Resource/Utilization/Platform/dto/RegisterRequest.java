package com.project.Lab.Resource.Utilization.Platform.dto;

import jakarta.validation.constraints.*;

public class RegisterRequest {

    @NotBlank @Size(max=60)
    private String firstName;
    @NotBlank @Size(max=60)
    private String lastName;
    @NotBlank @Email @Size(max=200)
    private String email;
    @NotBlank @Size(min=8,max=72)
    private String password;
    private String phone;
    private Integer roleId;
    @Size(max=40)
    private String requestedRole;

    public String getRequestedRole() { return requestedRole; }
    public void setRequestedRole(String requestedRole) { this.requestedRole = requestedRole; }
    private Integer institutionId;

    // Generate Getters & Setters

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    public Integer getInstitutionId() {
        return institutionId;
    }
    private String institutionName;

    public String getInstitutionName() {
        return institutionName;
    }

    public void setInstitutionName(String institutionName) {
        this.institutionName = institutionName;
    }

    public void setInstitutionId(Integer institutionId) {
        this.institutionId = institutionId;
    }
}