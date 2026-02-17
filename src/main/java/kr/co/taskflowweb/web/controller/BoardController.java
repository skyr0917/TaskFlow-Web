package kr.co.taskflowweb.web.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/board")
public class BoardController {

    @GetMapping("/write")
    public String write(Model model) {
        model.addAttribute("title", "글 작성");
        return "board/write";
    }
}
