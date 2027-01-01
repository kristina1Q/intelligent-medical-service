package com.zhipeiyi.medical.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(nullable = false)
    private Integer floor;

    @Column(name = "specialty_tags", nullable = false, length = 512)
    private String specialtyTags;

    @Column(length = 512)
    private String description;

    public Department() {}

    public Department(String code, String name, Integer floor, String specialtyTags, String description) {
        this.code = code;
        this.name = name;
        this.floor = floor;
        this.specialtyTags = specialtyTags;
        this.description = description;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getFloor() { return floor; }
    public void setFloor(Integer floor) { this.floor = floor; }
    public String getSpecialtyTags() { return specialtyTags; }
    public void setSpecialtyTags(String specialtyTags) { this.specialtyTags = specialtyTags; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
