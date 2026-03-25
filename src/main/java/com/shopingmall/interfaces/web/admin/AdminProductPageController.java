package com.shopingmall.interfaces.web.admin;

import com.shopingmall.application.product.AdminProductApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
public class AdminProductPageController {

    private final AdminProductApplicationService adminProductApplicationService;

    @GetMapping
    public String page(Model model) {
        model.addAttribute("products", adminProductApplicationService.getProducts());
        model.addAttribute("createForm", new ProductForm("", 0, 0));
        model.addAttribute("updateForm", new ProductForm("", 0, 0));
        return "admin/products";
    }

    @PostMapping("/create")
    public String create(@ModelAttribute("createForm") ProductForm form) {
        adminProductApplicationService.createProduct(form.name(), form.price(), form.stockQuantity());
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/update")
    public String update(@PathVariable Long id, @ModelAttribute("updateForm") ProductForm form) {
        adminProductApplicationService.updateProduct(id, form.name(), form.price(), form.stockQuantity());
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        adminProductApplicationService.deleteProduct(id);
        return "redirect:/admin/products";
    }

    public record ProductForm(String name, Integer price, Integer stockQuantity) {
        public ProductForm {
            if (name == null) {
                name = "";
            }
            if (price == null) {
                price = 0;
            }
            if (stockQuantity == null) {
                stockQuantity = 0;
            }
        }
    }
}
