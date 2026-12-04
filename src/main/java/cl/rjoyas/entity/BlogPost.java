package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "blog_posts")
public class BlogPost {
 @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @Column(nullable = false, unique = true) private String slug;
 @Column(nullable = false) private String title;
 @Column(nullable = false) private String category;
 @Column(nullable = false, columnDefinition = "TEXT") private String excerpt;
 @Column(nullable = false, columnDefinition = "TEXT") private String content;
 @Column(name = "image_url") private String imageUrl;
 @Column(nullable = false) private boolean published;
 @Column(name = "created_at", nullable = false) @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime createdAt = LocalDateTime.now();
 @Column(name = "updated_at", nullable = false) @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime updatedAt = LocalDateTime.now();

 @PrePersist void beforeInsert() { updatedAt = LocalDateTime.now(); }
 @PreUpdate void beforeUpdate() { updatedAt = LocalDateTime.now(); }

 public Long getId() { return id; }
 public String getSlug() { return slug; }
 public void setSlug(String value) { slug = value; }
 public String getTitle() { return title; }
 public void setTitle(String value) { title = value; }
 public String getCategory() { return category; }
 public void setCategory(String value) { category = value; }
 public String getExcerpt() { return excerpt; }
 public void setExcerpt(String value) { excerpt = value; }
 public String getContent() { return content; }
 public void setContent(String value) { content = value; }
 public String getImageUrl() { return imageUrl; }
 public void setImageUrl(String value) { imageUrl = value; }
 public boolean isPublished() { return published; }
 public void setPublished(boolean value) { published = value; }
 public LocalDateTime getCreatedAt() { return createdAt; }
 public LocalDateTime getUpdatedAt() { return updatedAt; }
}
