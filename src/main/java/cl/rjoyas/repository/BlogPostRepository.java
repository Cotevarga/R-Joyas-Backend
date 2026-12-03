package cl.rjoyas.repository;

import cl.rjoyas.entity.BlogPost;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BlogPostRepository extends JpaRepository<BlogPost, Long> {
 List<BlogPost> findByPublishedTrueOrderByCreatedAtAsc();
 List<BlogPost> findAllByOrderByUpdatedAtDesc();
 Optional<BlogPost> findBySlug(String slug);
 boolean existsBySlug(String slug);
}
