package com.shopingmall.interfaces.web.user;

import com.shopingmall.application.product.ProductQueryService;
import com.shopingmall.domain.auth.model.Member;
import com.shopingmall.domain.auth.repository.MemberRepository;
import com.shopingmall.domain.product.model.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/")
@RequiredArgsConstructor
public class UserViewController {

    private final ProductQueryService productQueryService;
    private final MemberRepository memberRepository;
    private static final int PAGE_SIZE = 30;

    /**
     * 메인 페이지 - 인기순(클릭수) 상품 표시
     */
    @GetMapping
    public String index(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "sort", defaultValue = "clicks") String sort,
            Model model,
            Authentication authentication) {
        
        // 상품 조회 (최대 30개)
        List<Product> products = productQueryService.findProducts()
                .stream()
                .limit(PAGE_SIZE)
                .collect(Collectors.toList());
        
        model.addAttribute("products", products);
        model.addAttribute("authentication", authentication);
        
        return "user/index";
    }

    /**
     * 카테고리별 상품 검색
     */
    @GetMapping("/category")
    public String category(
            @RequestParam(value = "category", defaultValue = "all") String category,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "sort", defaultValue = "clicks") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model,
            Authentication authentication) {
        
        // 상품 조회
        List<Product> products = productQueryService.findProducts()
                .stream()
                .skip((long) page * PAGE_SIZE)
                .limit(PAGE_SIZE)
                .collect(Collectors.toList());
        
        String categoryName = mapCategoryName(category);
        
        model.addAttribute("products", products);
        model.addAttribute("category", category);
        model.addAttribute("categoryName", categoryName);
        model.addAttribute("sort", sort);
        model.addAttribute("page", page);
        model.addAttribute("authentication", authentication);
        
        return "user/category";
    }

    /**
     * 사용자 프로필 페이지
     */
    @GetMapping("/user/profile")
    public String profile(Model model, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        
        // 사용자 정보 조회
        String username = authentication.getName();
        Member user = memberRepository.findByUsername(username).orElse(null);
        
        if (user != null) {
            model.addAttribute("user", user);
        }
        
        return "user/profile";
    }

    /**
     * 로그인 페이지
     */
    @GetMapping("/login")
    public String login(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            return "redirect:/";
        }
        return "auth/login";
    }

    /**
     * 회원가입 페이지
     */
    @GetMapping("/signup")
    public String signup(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            return "redirect:/";
        }
        return "auth/signup";
    }

    /**
     * 검색 페이지
     */
    @GetMapping("/search")
    public String search(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "sort", defaultValue = "clicks") String sort,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model,
            Authentication authentication) {
        
        List<Product> products;
        
        if (search != null && !search.isBlank()) {
            // 검색 기능 (이름으로 필터링)
            products = productQueryService.findProducts()
                    .stream()
                    .filter(p -> p.getName().toLowerCase().contains(search.toLowerCase()))
                    .skip((long) page * PAGE_SIZE)
                    .limit(PAGE_SIZE)
                    .collect(Collectors.toList());
        } else {
            products = productQueryService.findProducts()
                    .stream()
                    .skip((long) page * PAGE_SIZE)
                    .limit(PAGE_SIZE)
                    .collect(Collectors.toList());
        }
        
        model.addAttribute("products", products);
        model.addAttribute("search", search);
        model.addAttribute("sort", sort);
        model.addAttribute("page", page);
        model.addAttribute("authentication", authentication);
        
        return "user/index";
    }

    /**
     * 관리자 대시보드
     */
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        
        // TODO: 관리자 권한 확인 (추후 @PreAuthorize로 처리)
        
        return "admin/dashboard";
    }

    /**
     * 카테고리명 매핑
     */
    private String mapCategoryName(String category) {
        return switch (category) {
            case "top" -> "상의";
            case "bottom" -> "하의";
            case "outer" -> "아우터";
            case "dress" -> "드레스";
            case "shoes" -> "신발";
            case "bag" -> "가방";
            case "accessory" -> "악세서리";
            default -> "전체 상품";
        };
    }
}
