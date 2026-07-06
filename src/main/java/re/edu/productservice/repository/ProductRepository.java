package re.edu.productservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import re.edu.productservice.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
}