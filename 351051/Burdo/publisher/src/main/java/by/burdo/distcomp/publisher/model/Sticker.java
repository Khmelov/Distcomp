package by.burdo.distcomp.publisher.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;


@Entity
@Table(name = "tbl_sticker")
public class Sticker extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 32)
    private String name;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
