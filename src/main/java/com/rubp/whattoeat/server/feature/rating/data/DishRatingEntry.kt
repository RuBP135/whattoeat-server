package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.dish.data.DishEntry
import jakarta.persistence.CheckConstraint
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Index
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.hibernate.annotations.OnDelete
import org.hibernate.annotations.OnDeleteAction

@Entity
@Table(
    name = "dish_rating",
    indexes = [Index(columnList = "dish_id")],
    uniqueConstraints = [UniqueConstraint(columnNames = ["stall_rating_id", "dish_id"])],
    check = [CheckConstraint(name = "ck_dish_rating_score", constraint = "score in (0, 0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5)")],
)
class DishRatingEntry(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stall_rating_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    var stallRating: StallRatingEntry,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dish_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    var dish: DishEntry,

    @Column(nullable = false)
    var score: Double
)
