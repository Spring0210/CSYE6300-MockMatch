package com.mockmatch.block;

import com.mockmatch.auth.CurrentUser;
import com.mockmatch.block.BlockDtos.BlockRequest;
import com.mockmatch.block.BlockDtos.BlockView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** The signed-in student's block list. */
@RestController
@RequestMapping("/api/me/blocks")
public class BlockController {
    private final BlockService service;

    public BlockController(BlockService service) {
        this.service = service;
    }

    @GetMapping
    public List<BlockView> list(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        return service.list(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BlockView block(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @Valid @RequestBody BlockRequest req) {
        return service.block(me.id(), req.userId());
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long userId) {
        service.unblock(me.id(), userId);
    }
}
