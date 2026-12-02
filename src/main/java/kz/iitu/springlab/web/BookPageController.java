package kz.iitu.springlab.web;

import kz.iitu.springlab.catalog.BookDto;
import kz.iitu.springlab.catalog.BookRequest;
import kz.iitu.springlab.catalog.BookService;
import kz.iitu.springlab.catalog.Genre;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/books")
public class BookPageController {

    private final BookService service;

    public BookPageController(BookService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String author, Model model) {
        model.addAttribute("books", service.findAll(author));
        model.addAttribute("author", author);
        model.addAttribute("genres", Genre.values());
        model.addAttribute("title", "Catalogue");
        return "books/list";   // → templates/books/list.html
    }

    /** Post/Redirect/Get: create, put a flash message, answer 302 to GET /books. */
    @PostMapping
    public String create(@RequestParam String title,
                         @RequestParam(defaultValue = "Unknown") String author,
                         @RequestParam(defaultValue = "OTHER") Genre genre,
                         @RequestParam int year,
                         RedirectAttributes redirect) {
        BookDto saved = service.create(new BookRequest(title, author, genre, year));
        redirect.addFlashAttribute("message", "Book «" + saved.title() + "» has been added");
        return "redirect:/books";
    }
}
