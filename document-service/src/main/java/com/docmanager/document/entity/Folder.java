package com.docmanager.document.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "folders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Folder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Setter
    @Column(nullable = false)
    private String name;

    // mein Elternordner (null = ich bin ganz oben)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Folder parent;

    public Folder(String name, Folder parent) {
        this.name = name;
        this.parent = parent;
    }

    /** Ein Ordner darf nicht unter sich selbst oder einem seiner Unterordner landen. */
    public void moveTo(Folder newParent) {
        List<Folder> visited = new ArrayList<>(); // schützt vor bereits vorhandenen Zyklen in den Daten
        for (Folder f = newParent; f != null && !visited.contains(f); f = f.getParent()) {
            if (f == this || (id != null && id.equals(f.getId()))) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Ein Ordner kann nicht in sich selbst verschoben werden");
            }
            visited.add(f);
        }
        this.parent = newParent;
    }
}
