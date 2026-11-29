package com.lumen.analytics;
import org.junit.jupiter.api.Test;import java.util.List;import static org.junit.jupiter.api.Assertions.*;
class CorrelationEngineTest {
 @Test void computesPearsonAndRequiresFivePairedSamples(){CorrelationEngine e=new CorrelationEngine();assertTrue(e.pearson(List.of(1d,2d,3d,4d,5d),List.of(2d,4d,6d,8d,10d)).orElseThrow().coefficient()>.999);assertTrue(e.pearson(List.of(1d,2d,3d,4d),List.of(2d,4d,6d,8d)).isEmpty());}
 @Test void constantSeriesHasNoDefinedCorrelation(){assertTrue(new CorrelationEngine().pearson(List.of(1d,1d,1d,1d,1d),List.of(1d,2d,3d,4d,5d)).isEmpty());}
}
