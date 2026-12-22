package de.hilling.junit.cdi.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/**
 * An entity whose id is assigned by the test, so two tests can use the same id.
 */
@Entity
public class ArticleEntity {

    @Id
    private long id;

    private String name;

    protected ArticleEntity() {
    }

    public ArticleEntity(long id, String name) {
        this.id = id;
        this.name = name;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
