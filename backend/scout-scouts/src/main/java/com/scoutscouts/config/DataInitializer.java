package com.scoutscouts.config;

import com.scoutscouts.model.Category;
import com.scoutscouts.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(CategoryRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                    createCat("Shelter", "shelter"),
                    createCat("Bags", "bags"),
                    createCat("Bedding", "bedding"),
                    createCat("Cooking", "cooking"),
                    createCat("Footwear", "footwear"),
                    createCat("Clothing", "clothing"),
                    createCat("Other", "other")
                ));
                System.out.println("Categories initialized!");
            }
        };
    }

    private Category createCat(String name, String slug) {
        Category c = new Category();
        c.setName(name);
        c.setSlug(slug);
        return c;
    }
}