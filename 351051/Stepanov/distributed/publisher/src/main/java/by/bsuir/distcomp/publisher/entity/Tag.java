package by.bsuir.distcomp.publisher.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "tbl_tag",
       uniqueConstraints = @UniqueConstraint(name = "uq_tbl_tag_name", columnNames = "name"))
public class Tag extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String name;

    @ManyToMany(mappedBy = "tags")
    private Set<Story> stories = new HashSet<>();

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Set<Story> getStories() { return stories; }
    public void setStories(Set<Story> stories) { this.stories = stories; }
}
