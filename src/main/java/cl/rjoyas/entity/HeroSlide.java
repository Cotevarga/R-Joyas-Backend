package cl.rjoyas.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "hero_slides")
public class HeroSlide {
 @Id
 @GeneratedValue(strategy = GenerationType.IDENTITY)
 private Long id;
 @Column(nullable = false)
 private String title;
 @Column(columnDefinition = "TEXT")
 private String subtitle;
 @Column(name = "image_url", nullable = false, columnDefinition = "TEXT")
 private String imageUrl;
 @Column(name = "media_type")
 private String mediaType = "IMAGE";
 @Column(name = "button_text", nullable = false)
 private String buttonText;
 @Column(name = "target_url", nullable = false, columnDefinition = "TEXT")
 private String targetUrl;
 @Column(name = "sort_order", nullable = false)
 private int sortOrder;
 @Column(nullable = false)
 private boolean active = true;

 public Long getId() { return id; }
 public String getTitle() { return title; }
 public void setTitle(String value) { title = value; }
 public String getSubtitle() { return subtitle; }
 public void setSubtitle(String value) { subtitle = value; }
 public String getImageUrl() { return imageUrl; }
 public void setImageUrl(String value) { imageUrl = value; }
 public String getMediaType() { return mediaType == null ? "IMAGE" : mediaType; }
 public void setMediaType(String value) { mediaType = value; }
 public String getButtonText() { return buttonText; }
 public void setButtonText(String value) { buttonText = value; }
 public String getTargetUrl() { return targetUrl; }
 public void setTargetUrl(String value) { targetUrl = value; }
 public int getSortOrder() { return sortOrder; }
 public void setSortOrder(int value) { sortOrder = value; }
 public boolean isActive() { return active; }
 public void setActive(boolean value) { active = value; }
}
