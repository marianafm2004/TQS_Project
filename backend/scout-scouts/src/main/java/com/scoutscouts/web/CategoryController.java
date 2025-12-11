package com.scoutscouts.web;

import com.scoutscouts.model.Category;
import com.scoutscouts.repository.CategoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@CrossOrigin(origins = "*")
public class CategoryController {

    private final CategoryRepository categoryRepo;

    public CategoryController(CategoryRepository categoryRepo) {
        this.categoryRepo = categoryRepo;
    }

    // List all categories
    @GetMapping
    public ResponseEntity<List<Category>> listAll() {
        return ResponseEntity.ok(categoryRepo.findAll());
    }

    // Get category by ID
    @GetMapping("/{id}")
    public ResponseEntity<Category> getById(@PathVariable Long id) {
        return categoryRepo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Get category by slug
    @GetMapping("/slug/{slug}")
    public ResponseEntity<Category> getBySlug(@PathVariable String slug) {
        return categoryRepo.findBySlug(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Create category (admin only ideally)
    @PostMapping
    public ResponseEntity<Category> create(@RequestBody CategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setSlug(request.slug() != null ? request.slug() : 
                        request.name().toLowerCase().replaceAll("\\s+", "-"));
        
        Category saved = categoryRepo.save(category);
        return ResponseEntity.ok(saved);
    }

    // DTO for creating categories
    public record CategoryRequest(
            String name,
            String slug
    ) {}
}