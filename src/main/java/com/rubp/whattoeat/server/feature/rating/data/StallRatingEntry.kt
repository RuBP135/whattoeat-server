package com.rubp.whattoeat.server.feature.rating.data

import com.rubp.whattoeat.server.feature.account.data.AccountEntry
import com.rubp.whattoeat.server.feature.stall.data.StallEntry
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
import org.hibernate.annotations.ColumnDefault
import org.hibernate.annotations.OnDelete
import org.hibernate.annotations.OnDeleteAction
import java.time.Instant

@Entity
@Table(
    name = "stall_rating",
    indexes = [Index(columnList = "stall_id, created_at DESC, id DESC, commenter_id, score")],
    check = [CheckConstraint(name = "ck_stall_rating_score", constraint = "score in (0, 0.5, 1, 1.5, 2, 2.5, 3, 3.5, 4, 4.5, 5)")],
)
class StallRatingEntry(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stall_id", nullable = false, updatable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    var stall: StallEntry,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "commenter_id", nullable = false, updatable = false)
    var commenter: AccountEntry,

    @Column(nullable = false)
    var score: Double,

    @Column(length = 1000)
    var comment: String? = null,

    @Column(nullable = false)
    @ColumnDefault("false")
    var anonymous: Boolean = false,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant
)
