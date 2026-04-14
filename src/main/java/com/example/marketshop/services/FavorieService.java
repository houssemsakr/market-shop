package com.example.marketshop.services;

import com.example.marketshop.models.Client;
import com.example.marketshop.models.Favorie;
import com.example.marketshop.models.Products;
import com.example.marketshop.repositories.ClientRepository;
import com.example.marketshop.repositories.FavorieRepository;
import com.example.marketshop.repositories.ProductsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FavorieService {

    @Autowired
    private FavorieRepository favorieRepository;
    @Autowired
    private ClientRepository clientRepository;
    @Autowired
    private ProductsRepository productsRepository;

    // CREATE - Ajouter un produit aux favoris
    public Favorie addToFavoris(Favorie favorie) {
        return favorieRepository.save(favorie);
    }

    // READ -
    public List<Favorie> getAllFavoris() {
        return favorieRepository.findAll();
    }



    // DELETE
    public void deleteFavoris(Long id) {
        Favorie favorie = favorieRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Élément non trouvé dans les favoris"));
        favorieRepository.delete(favorie);
    }



    public Favorie AjouterFavorie(Long idclient,Long idproduit, Favorie favorie) {

        Client client = clientRepository.findById(idclient).get();
        Products products = productsRepository.findById(idproduit).get();
        favorie.setProducts(products);
        favorie.setClient(client);

        return favorieRepository.save(favorie);
    }
    public List<Favorie> getFavorieById(Long idClient) {
        return favorieRepository.findFavorieByClientIdJPQL(idClient) ;
    }




}