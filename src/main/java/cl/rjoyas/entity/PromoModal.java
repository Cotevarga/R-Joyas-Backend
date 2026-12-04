package cl.rjoyas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "promo_modal")
public class PromoModal {
 @Id
 private Long id;
 @Column(nullable = false)
 private boolean active;
 @Column(nullable = false)
 private String title;
 @Column(columnDefinition = "TEXT")
 private String subtitle;
 @Column(columnDefinition = "TEXT")
 private String description;
 @Column(name = "image_url", columnDefinition = "TEXT")
 private String imageUrl;
 @Column(name = "media_type")
 private String mediaType = "IMAGE";
 @Column(name = "button_text", nullable = false)
 private String buttonText;
 @Column(name = "target_url", nullable = false, columnDefinition = "TEXT")
 private String targetUrl;

 public Long getId() { return id; }
 public void setId(Long value) { id = value; }
 public boolean isActive() { return active; }
 public void setActive(boolean value) { active = value; }
 public String getTitle() { return title; }
 public void setTitle(String value) { title = value; }
 public String getSubtitle() { return subtitle; }
 public void setSubtitle(String value) { subtitle = value; }
 public String getDescription() { return description; }
 public void setDescription(String value) { description = value; }
 public String getImageUrl() { return imageUrl; }
 public void setImageUrl(String value) { imageUrl = value; }
 public String getMediaType() { return mediaType == null ? "IMAGE" : mediaType; }
 public void setMediaType(String value) { mediaType = value; }
 public String getButtonText() { return buttonText; }
 public void setButtonText(String value) { buttonText = value; }
 public String getTargetUrl() { return targetUrl; }
 public void setTargetUrl(String value) { targetUrl = value; }
}
