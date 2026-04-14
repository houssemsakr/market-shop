package com.example.marketshop.controllers;

import com.example.marketshop.models.Favorie;
import com.example.marketshop.services.FavorieService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/favorie")
public class FavorieController {

    @Autowired
    private FavorieService favorieService;

    @PostMapping("/add")
    Favorie addToFavoris(@RequestBody Favorie favorie) {
        return favorieService.addToFavoris(favorie);
    }

    @GetMapping("/favorieList")
    List<Favorie> getAllFavoris(){
        return favorieService.getAllFavoris();
    }


    @PostMapping("/addfavoribyclient/{idclient}/{idproduit}")
    public Favorie AjouterFavorie(@PathVariable Long idclient, @PathVariable Long idproduit, @RequestBody Favorie favorie) {

        return favorieService.AjouterFavorie(idclient, idproduit, favorie);
    }

    @GetMapping("/byclient/{idClient}")
    public ResponseEntity<List<Favorie>> getFavorieByClient(@PathVariable Long idClient) {
        List<Favorie> favoris = favorieService.getFavorieById(idClient);
        return ResponseEntity.ok(favoris);
    }
    @DeleteMapping("/delete/{id}")
    void deleteFavoris(@PathVariable Long id) {
        favorieService.deleteFavoris(id);
    }

}