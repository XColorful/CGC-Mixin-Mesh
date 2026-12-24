package dev.xcolorful.cgcmixin.mesh.core.api.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;

/**
 * 待人工审查的完全由 Agent 高度自动化生成的代码
 * <ol>
 *     <li>添加标记时，放在 {@link PureAiGenerated} 上一行</li>
 *     <li>当 {@link PureAiGenerated} 仅对已有代码进行修复时，以全限定名形式添加此标记</li>
 *     <li>对非 {@link PureAiGenerated} 代码继续进行高度模板化地填充或极为简单的复制粘贴时，不使用该标记</li>
 * </ol>
 * 当看到该标注时：
 * <ul>
 *     <li>当前状态为开发阶段，尚未发布</li>
 * </ul>
 */
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface NeedHumanReview {
    /**
     * 需要执行修改的内容
     */
    String[] todo() default {};
    /**
     * 注释说明
     */
    String[] comments() default {};
}
