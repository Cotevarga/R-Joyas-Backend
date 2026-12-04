package cl.rjoyas.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "about_content")
public class AboutContent {
 @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @Column(name = "hero_title", nullable = false) private String heroTitle;
 @Column(name = "hero_intro", nullable = false, columnDefinition = "TEXT") private String heroIntro;
 @Column(name = "history_title", nullable = false) private String historyTitle;
 @Column(name = "history_paragraph_one", nullable = false, columnDefinition = "TEXT") private String historyParagraphOne;
 @Column(name = "history_paragraph_two", nullable = false, columnDefinition = "TEXT") private String historyParagraphTwo;
 @Column(name = "quality_title", nullable = false) private String qualityTitle;
 @Column(name = "quality_paragraph_one", nullable = false, columnDefinition = "TEXT") private String qualityParagraphOne;
 @Column(name = "quality_paragraph_two", nullable = false, columnDefinition = "TEXT") private String qualityParagraphTwo;
 @Column(name = "passion_title", nullable = false) private String passionTitle;
 @Column(name = "passion_paragraph_one", nullable = false, columnDefinition = "TEXT") private String passionParagraphOne;
 @Column(name = "passion_paragraph_two", nullable = false, columnDefinition = "TEXT") private String passionParagraphTwo;
 @Column(nullable = false) private String quote;
 @Column(name = "updated_at", nullable = false) @com.fasterxml.jackson.annotation.JsonFormat(pattern="yyyy-MM-dd'T'HH:mm:ss",timezone="America/Santiago") private LocalDateTime updatedAt = LocalDateTime.now();

 @PreUpdate void beforeUpdate() { updatedAt = LocalDateTime.now(); }

 public Long getId() { return id; }
 public String getHeroTitle() { return heroTitle; }
 public void setHeroTitle(String value) { heroTitle = value; }
 public String getHeroIntro() { return heroIntro; }
 public void setHeroIntro(String value) { heroIntro = value; }
 public String getHistoryTitle() { return historyTitle; }
 public void setHistoryTitle(String value) { historyTitle = value; }
 public String getHistoryParagraphOne() { return historyParagraphOne; }
 public void setHistoryParagraphOne(String value) { historyParagraphOne = value; }
 public String getHistoryParagraphTwo() { return historyParagraphTwo; }
 public void setHistoryParagraphTwo(String value) { historyParagraphTwo = value; }
 public String getQualityTitle() { return qualityTitle; }
 public void setQualityTitle(String value) { qualityTitle = value; }
 public String getQualityParagraphOne() { return qualityParagraphOne; }
 public void setQualityParagraphOne(String value) { qualityParagraphOne = value; }
 public String getQualityParagraphTwo() { return qualityParagraphTwo; }
 public void setQualityParagraphTwo(String value) { qualityParagraphTwo = value; }
 public String getPassionTitle() { return passionTitle; }
 public void setPassionTitle(String value) { passionTitle = value; }
 public String getPassionParagraphOne() { return passionParagraphOne; }
 public void setPassionParagraphOne(String value) { passionParagraphOne = value; }
 public String getPassionParagraphTwo() { return passionParagraphTwo; }
 public void setPassionParagraphTwo(String value) { passionParagraphTwo = value; }
 public String getQuote() { return quote; }
 public void setQuote(String value) { quote = value; }
 public LocalDateTime getUpdatedAt() { return updatedAt; }
}
