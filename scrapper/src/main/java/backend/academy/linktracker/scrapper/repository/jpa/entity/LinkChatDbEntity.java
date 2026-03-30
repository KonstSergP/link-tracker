package backend.academy.linktracker.scrapper.repository.jpa.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "link_chat")
@Getter
@Setter
@NoArgsConstructor
public class LinkChatDbEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id")
    private ChatDbEntity chat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "link_id")
    private LinkDbEntity link;

    @ManyToMany(
            fetch = FetchType.LAZY,
            cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinTable(
            name = "link_tag",
            joinColumns = @JoinColumn(name = "link_chat_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private List<TagDbEntity> tags = new ArrayList<>();
}
