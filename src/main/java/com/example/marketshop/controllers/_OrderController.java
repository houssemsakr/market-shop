package com.example.marketshop.controllers;

import com.example.marketshop.models._Order;
import com.example.marketshop.request.OrderRequestDTO;
import com.example.marketshop.response.OrderResponseDTO;
import com.example.marketshop.services._OrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/orders")
public class _OrderController {

    @Autowired
    private _OrderService orderService;

    @PostMapping("/create-with-items")
    public ResponseEntity<?> createOrderWithItems(@RequestBody OrderRequestDTO orderRequest) {
        try {
            System.out.println("=== Controller: createOrderWithItems called ===");
            System.out.println("Request body: " + orderRequest);

            _Order newOrder = orderService.createOrderWithItems(orderRequest);
            System.out.println("Order created successfully: " + newOrder.getId());

            // Convertir l'entité _Order en OrderResponseDTO
            OrderResponseDTO responseDTO = convertToOrderResponseDTO(newOrder);

            // Retourner le DTO au lieu de l'entité
            return new ResponseEntity<>(responseDTO, HttpStatus.OK);
        } catch (IllegalArgumentException e) {
            System.out.println("Validation error: " + e.getMessage());
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage(), "status", "BAD_REQUEST"));
        } catch (RuntimeException e) {
            System.out.println("Runtime error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage(), "status", "NOT_FOUND"));
        } catch (Exception e) {
            System.out.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Internal server error", "status", "INTERNAL_SERVER_ERROR"));
        }
    }

    // Méthode de conversion
    private OrderResponseDTO convertToOrderResponseDTO(_Order order) {
        OrderResponseDTO dto = new OrderResponseDTO();

        dto.setId(order.getId());
        dto.setCity(order.getCity());
        dto.setNeighborhood(order.getNeighborhood());
        dto.setPost(order.getPost());
        dto.setStatus(order.getStatus());

        // Client ID
        if (order.getClient() != null) {
            dto.setClientId(order.getClient().getId());
        }

        // Calculer le total amount
        if (order.getOrderItems() != null && !order.getOrderItems().isEmpty()) {
            dto.setTotalAmount(order.getTotalAmount());
        } else {
            dto.setTotalAmount(0.0);
        }

        // Convertir les OrderItems
        if (order.getOrderItems() != null) {
            List<OrderResponseDTO.OrderItemDTO> itemDTOs = order.getOrderItems().stream()
                    .map(orderItem -> {
                        OrderResponseDTO.OrderItemDTO itemDTO = new OrderResponseDTO.OrderItemDTO();

                        itemDTO.setProductId(orderItem.getProduct() != null ? orderItem.getProduct().getId() : null);
                        itemDTO.setProductName(orderItem.getProduct() != null ? orderItem.getProduct().getName() : "Produit inconnu");
                        itemDTO.setQuantity(orderItem.getQuantity());
                        itemDTO.setUnitPrice(orderItem.getUnitPrice());
                        itemDTO.setSubtotal(orderItem.getSubtotal());

                        return itemDTO;
                    })
                    .collect(Collectors.toList());

            dto.setItems(itemDTOs);
        }

        return dto;
    }


    @GetMapping("/Allorder")
    public ResponseEntity<List<OrderResponseDTO>> getAllOrders() {
        List<_Order> orders = orderService.getAllOrders();
        List<OrderResponseDTO> responseDTOs = orders.stream()
                .map(this::convertToOrderResponseDTO)
                .collect(Collectors.toList());
        return new ResponseEntity<>(responseDTOs, HttpStatus.OK);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDTO> getOrderById(@PathVariable Long id) {
        try {
            _Order order = orderService.getOrderById(id);
            OrderResponseDTO responseDTO = convertToOrderResponseDTO(order);
            return new ResponseEntity<>(responseDTO, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<OrderResponseDTO> updateOrder(@PathVariable Long id, @RequestBody _Order orderDetails) {
        try {
            _Order updatedOrder = orderService.updateOrder(id, orderDetails);
            OrderResponseDTO responseDTO = convertToOrderResponseDTO(updatedOrder);
            return new ResponseEntity<>(responseDTO, HttpStatus.OK);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
    }
    @PostMapping("/addorderbyclient/{idclient}/{idproducts}")
    public _Order addOrderByClient(@PathVariable Long idclient,@PathVariable Long idproducts, @RequestBody _Order order) {
        return orderService.ajouterOrder(idclient,idproducts, order);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteOrder(@PathVariable Long id) {
        try {
            orderService.deleteOrder(id);
            return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        } catch (RuntimeException e) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }
    }

}