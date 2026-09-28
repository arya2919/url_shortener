package com.arya.shortener.api.entity;
import jakarta.persistence.*;import java.time.LocalDate;
@Entity @Table(name="click_stats",uniqueConstraints=@UniqueConstraint(columnNames={"short_code","day"})) public class ClickStats {@Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @Column(name="short_code",nullable=false) private String shortCode; @Column(nullable=false) private LocalDate day; @Column(nullable=false) private long count; protected ClickStats(){} }
