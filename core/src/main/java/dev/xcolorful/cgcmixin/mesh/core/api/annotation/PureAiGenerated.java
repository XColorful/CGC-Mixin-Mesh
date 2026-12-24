package dev.xcolorful.cgcmixin.mesh.core.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

/**
 * 完全由 Agent 高度自动化生成的代码的标记
 * <ol>
 *     <li>当人工逐步骤指导或干预时，AI 充当“工具”，不属于该标记范围</li>
 *     <li>对已有代码进行修补则不添加该标记；对新生成的类或方法添加此标记，并添加 {@link NeedHumanReview}</li>
 *     <li>包含此标记的类，不作为标准示范，同构模仿已有 {@link PureAiGenerated} 生成的代码仍然需添加该标记</li>
 * </ol>
 * 当看到该标注时：
 * <ul>
 *     <li>默认不作为稳定 API，扩展模组作者需关注后续变更</li>
 *     <li>移除 {@link NeedHumanReview} 仅表示维护者审查过代码</li>
 *     <li>仅当维护者视为认可的设计实现时，移除该标记，表示完全浏览</li>
 * </ul>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface PureAiGenerated {
    /**
     * 注释说明，面向人工后续维护和扩展模组作者
     */
    String[] comments() default {};
}
