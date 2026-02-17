package io.github.leopc17.productrestfulapi;

import jakarta.persistence.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.MapperFeature;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

}

@Entity
@Data
@Table(name = Product.TABLE_NAME)
class Product {

    public static final String TABLE_NAME = "tb_products";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String name;

    @Column
    private BigDecimal price;
}

interface ProductRepository extends JpaRepository<Product, Long> {

}

@Service
@RequiredArgsConstructor
class ProductService {

    private final ProductRepository productRepository;

    public Product create(Product product) {
        return productRepository.save(product);
    }

    public Optional<Product> getById(Long id) {
        return productRepository.findById(id);
    }

    public List<Product> getAll() {
        return productRepository.findAll();
    }
}

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/products", produces = MediaType.APPLICATION_JSON_VALUE)
class ProductController {

    private final ProductService productService;

    @PostMapping
    public EntityModel<Product> create(@RequestBody final Product product) {
        Product createdProduct = productService.create(product);
        Link selfLink = linkTo(methodOn(ProductController.class).getById(product.getId())).withSelfRel();
        Link products = linkTo(methodOn(ProductController.class).getAll()).withRel("products");
        return EntityModel.of(createdProduct, selfLink, products);
    }

    @GetMapping
    public CollectionModel<EntityModel<Product>> getAll() {
        List<EntityModel<Product>> products = productService.getAll().stream()
                .map(product -> EntityModel.of(product,
                        linkTo(methodOn(ProductController.class).getById(product.getId())).withSelfRel(),
                        linkTo(methodOn(ProductController.class).getAll()).withRel("products")))
                .toList();

        Link selfLink = linkTo(methodOn(ProductController.class).getAll()).withSelfRel();
        return CollectionModel.of(products, selfLink);
    }

    @GetMapping("{id}")
    public EntityModel<Product> getById(@PathVariable Long id) {
        Optional<Product> productOpt = productService.getById(id);
        Link selfLink = linkTo(methodOn(ProductController.class).getById(id)).withSelfRel();

        if (productOpt.isEmpty()) {
            return EntityModel.of(new Product(), selfLink);
        }

        Product product = productOpt.get();
        Link products = linkTo(methodOn(ProductController.class).getAll()).withRel("products");

        return EntityModel.of(product, selfLink, products);
    }
}

@Configuration
class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer jacksonCustomizer() {
        return jsonMapperBuilder -> jsonMapperBuilder
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY);
    }
}