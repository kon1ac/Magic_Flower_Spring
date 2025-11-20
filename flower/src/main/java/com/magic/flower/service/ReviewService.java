package com.magic.flower.service;

import com.magic.flower.exception.ResourceNotFoundException;
import com.magic.flower.model.Review;
import com.magic.flower.repository.ReviewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReviewService {

    @Autowired
    private ReviewRepository reviewRepository;

    public List<Review> getProductReviews(Long productId) {
        return reviewRepository.findByProductProductId(productId);
    }

    public List<Review> getUserReviews(Long userId) {
        return reviewRepository.findByUserUserId(userId);
    }

    public List<Review> getApprovedReviews() {
        return reviewRepository.findByIsApprovedTrue();
    }

    public List<Review> getPendingReviews() {
        return reviewRepository.findByIsApprovedFalse();
    }

    public Review getReviewById(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
    }

    public Review saveReview(Review review) {
        return reviewRepository.save(review);
    }

    public Review approveReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + reviewId));
        review.setIsApproved(true);
        return reviewRepository.save(review);
    }

    public void deleteReview(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw new ResourceNotFoundException("Review not found with id: " + id);
        }
        reviewRepository.deleteById(id);
    }
}