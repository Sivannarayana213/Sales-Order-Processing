package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.ProductCandidate;
import com.stapta.salesorder.ai.ProductMatchDecision;
import com.stapta.salesorder.entity.Product;
import com.stapta.salesorder.repository.ProductRepository;
import dev.langchain4j.agent.tool.Tool;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class ProductMatcherService {

    private final ProductRepository productRepository;

    public ProductMatcherService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductMatchDecision match(String extractedProductName) {
        ProductMatchDecision decision = new ProductMatchDecision();
        if (extractedProductName == null || extractedProductName.isBlank()) {
            decision.setConfidence(0);
            decision.setReason("Empty product name");
            return decision;
        }

        String query = extractedProductName.trim();
        List<Product> candidates = productRepository.findTop10ByNameContainingIgnoreCase(query);
        if (candidates.isEmpty()) {
            decision.setConfidence(0);
            decision.setReason("No catalog candidates found");
            return decision;
        }

        Product best = null;
        double bestScore = 0.0;
        for (Product candidate : candidates) {
            double score = score(query, candidate.getName());
            if (score > bestScore) {
                bestScore = score;
                best = candidate;
            }
        }

        int confidence = (int) Math.round(bestScore * 100);
        if (best != null && confidence >= 60) {
            decision.setMatchedProductId(best.getId());
            decision.setMatchedProductName(best.getName());
            decision.setConfidence(confidence);
            decision.setReason("Matched by local similarity");
        } else {
            decision.setConfidence(confidence);
            decision.setReason("Low confidence local match");
        }
        return decision;
    }

    @Tool("Search top 10 products from catalog by name")
    public List<ProductCandidate> searchCatalog(String extractedProductName) {
        List<Product> products = productRepository.findTop10ByNameContainingIgnoreCase(extractedProductName.trim());
        return products.stream()
                .map(product -> new ProductCandidate(
                        product.getId(),
                        product.getName(),
                        product.getCategory()))
                .collect(Collectors.toList());
    }

    @Tool("Get one product by id")
    public ProductCandidate getProductById(Long productId) {
        return productRepository.findById(productId)
                .map(product -> new ProductCandidate(
                        product.getId(),
                        product.getName(),
                        product.getCategory()))
                .orElse(null);
    }

    public String normalizeStatus(Integer confidence, Long productId) {
        if (productId == null) {
            return "NEEDS_REVIEW";
        }
        int safeConfidence = confidence == null ? 0 : confidence;
        if (safeConfidence < 85) {
            return "NEEDS_REVIEW";
        }
        return "MATCHED";
    }

    private double score(String left, String right) {
        String l = normalize(left);
        String r = normalize(right);
        if (l.equals(r)) {
            return 0.98;
        }
        if (l.contains(r) || r.contains(l)) {
            return 0.90;
        }

        Set<String> lt = tokens(l);
        Set<String> rt = tokens(r);
        if (lt.isEmpty() || rt.isEmpty()) {
            return 0.0;
        }
        long intersection = lt.stream().filter(rt::contains).count();
        long union = Stream.concat(lt.stream(), rt.stream()).distinct().count();
        return union == 0 ? 0.0 : ((double) intersection / union);
    }

    private String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", " ").replaceAll("\\s+", " ").trim();
    }

    private Set<String> tokens(String value) {
        return Arrays.stream(value.split(" ")).filter(token -> !token.isBlank()).collect(Collectors.toSet());
    }
}
