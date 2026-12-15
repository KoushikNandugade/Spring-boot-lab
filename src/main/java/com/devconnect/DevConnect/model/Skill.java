package com.devconnect.DevConnect.model;

import jakarta.persistence.*;

@Entity
@Table(name = "skills")
public class Skill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name",unique = true, nullable = false)
    private String name;

    @Column(name = "category")
    private String category;

    public Skill() {}

    public Long getId() {
        return id;
    }

}
