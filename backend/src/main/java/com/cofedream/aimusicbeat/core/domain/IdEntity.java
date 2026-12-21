package com.cofedream.aimusicbeat.core.domain;

import com.cofedream.aimusicbeat.core.jpa.annotations.RedisBaseIdGenerator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;
import lombok.Data;
import org.springframework.data.domain.Persistable;

/**
 * @date : 2023-02-12
 */
@Data
@MappedSuperclass
public abstract class IdEntity implements Persistable<Long> {
	/**
	 * primary key
	 */
	@Id
	// @GenericGenerator(name = "RedisIdGen", type = RedisJPAIdGenerator.class)
	// @GeneratedValue(generator = "RedisIdGen")
    // @IdGeneratorType(RedisJPAIdGenerator.class)
    @RedisBaseIdGenerator
	@Column(name = "id")
	private Long id;

	@JsonIgnore
	@Transient // DATAJPA-622
	@Override
	public boolean isNew() {
		return null == getId();
	}
}
