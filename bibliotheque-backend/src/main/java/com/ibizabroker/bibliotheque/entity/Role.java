package com.ibizabroker.bibliotheque.entity;

import lombok.Data;

import jakarta.persistence.*;


@Data
@Entity
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer roleId;
    private String roleName;
}